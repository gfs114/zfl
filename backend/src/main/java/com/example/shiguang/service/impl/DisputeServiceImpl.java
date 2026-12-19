package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shiguang.common.Jsons;
import com.example.shiguang.common.OrderStatus;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ArbitrateDTO;
import com.example.shiguang.dto.DisputeCreateDTO;
import com.example.shiguang.entity.OrderDispute;
import com.example.shiguang.entity.OrderStatusLog;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.OrderDisputeMapper;
import com.example.shiguang.mapper.OrderStatusLogMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.ShootOrderMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.service.DisputeService;
import com.example.shiguang.vo.FeDisputeDetailVO;
import com.example.shiguang.vo.FeDisputeListVO;
import com.example.shiguang.vo.FeStatusLogVO;
import com.example.shiguang.vo.OrderDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 纠纷服务实现：申诉进入冻结态，管理员单事务完成仲裁、退款/结单、释档与扣信用分。 */
@Service
@RequiredArgsConstructor
public class DisputeServiceImpl implements DisputeService {

    /** 允许发起申诉的履约异常阶段 */
    private static final Set<String> DISPUTABLE = Set.of(
            OrderStatus.ACCEPTED, OrderStatus.SHOT_DONE, OrderStatus.SELECTING,
            OrderStatus.RETOUCHING, OrderStatus.PENDING_ACCEPTANCE, OrderStatus.REVISION_REQUESTED);

    /** 时间线展示格式 */
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderDisputeMapper disputeMapper;
    private final OrderStatusLogMapper logMapper;
    private final PhotographerProfileMapper profileMapper;
    private final ShootOrderMapper orderMapper;
    private final SysUserMapper sysUserMapper;
    private final OrderSupport support;
    private final OrderService orderService;

    @Override
    @Transactional
    public OrderDetailVO createDispute(Long orderId, DisputeCreateDTO dto) {
        ShootOrder order = support.getOrder(orderId);
        support.requireParticipantOrAdmin(order);
        if (!DISPUTABLE.contains(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持发起申诉");
        }
        SysUser applicant = support.currentUser();
        String applicantRole = order.getClientId().equals(applicant.getId()) ? "USER" : "PHOTOGRAPHER";

        OrderDispute dispute = new OrderDispute();
        dispute.setOrderId(orderId);
        dispute.setApplicantId(applicant.getId());
        dispute.setApplicantRole(applicantRole);
        dispute.setReasonType(dto.getReasonType());
        dispute.setDescription(dto.getDescription());
        dispute.setEvidenceUrls(Jsons.toJson(dto.getEvidenceUrls()));
        dispute.setDisputeStatus("OPEN");
        dispute.setRefundAmount(BigDecimal.ZERO);
        dispute.setCreditPenalty(0);
        disputeMapper.insert(dispute);

        // 订单常规流转冻结，进入纠纷状态
        support.transition(order, OrderStatus.DISPUTED, "发起纠纷申诉（" + dto.getReasonType() + "）：" + dto.getDescription());
        return orderService.getDetail(orderId);
    }

    @Override
    public PageResult<OrderDispute> pageAdmin(String disputeStatus, long pageNum, long pageSize) {
        Page<OrderDispute> page = new Page<>(pageNum, pageSize);
        Page<OrderDispute> result = disputeMapper.selectPage(page, new LambdaQueryWrapper<OrderDispute>()
                .eq(disputeStatus != null && !disputeStatus.isBlank(), OrderDispute::getDisputeStatus, disputeStatus)
                .orderByDesc(OrderDispute::getCreatedAt));
        return PageResult.of(result);
    }

    @Override
    @Transactional
    public OrderDetailVO arbitrate(Long disputeId, ArbitrateDTO dto) {
        OrderDispute dispute = disputeMapper.selectById(disputeId);
        if (dispute == null) {
            throw new ResourceNotFoundException("纠纷单不存在");
        }
        if (!"OPEN".equals(dispute.getDisputeStatus())) {
            throw new BusinessException("该纠纷已处理，无需重复仲裁");
        }
        ShootOrder order = support.getOrder(dispute.getOrderId());
        SysUser admin = support.currentUser();

        // 记录纠纷前所处阶段，用于判断是否拍摄前需要释放档期
        String preDisputeStatus = findPreDisputeStatus(order.getId());
        boolean beforeShooting = OrderStatus.ACCEPTED.equals(preDisputeStatus)
                || OrderStatus.PENDING_ACCEPT.equals(preDisputeStatus)
                || OrderStatus.PENDING_PAY.equals(preDisputeStatus);

        dispute.setHandlerAdminId(admin.getId());
        dispute.setHandledAt(LocalDateTime.now());
        dispute.setArbitrationResult(dto.getArbitrationResult());
        dispute.setCreditPenalty(dto.getCreditPenalty());

        if ("REFUND".equals(dto.getDecision())) {
            // 退款金额不得超过订单总额
            if (dto.getRefundAmount().compareTo(order.getTotalAmount()) > 0) {
                throw new BusinessException("退款金额不能超过订单总额");
            }
            dispute.setDisputeStatus("RESOLVED");
            dispute.setRefundAmount(dto.getRefundAmount());
            order.setPayStatus(dto.getRefundAmount().compareTo(order.getTotalAmount()) >= 0 ? "REFUNDED" : "PARTIAL_REFUNDED");
            support.transition(order, OrderStatus.ARBITRATED_REFUND,
                    "管理员裁决退款 ¥" + dto.getRefundAmount() + "：" + dto.getArbitrationResult());
            // 拍摄前仲裁退款需释放档期
            if (beforeShooting) {
                support.releaseSlot(order.getSlotId());
            }
        } else {
            // 驳回申诉，维持结单放款
            dispute.setDisputeStatus("REJECTED");
            dispute.setRefundAmount(BigDecimal.ZERO);
            order.setPayStatus("SETTLED");
            order.setCompletedAt(LocalDateTime.now());
            support.transition(order, OrderStatus.COMPLETED, "管理员驳回申诉，维持结单：" + dto.getArbitrationResult());
        }
        disputeMapper.updateById(dispute);

        // 扣减摄影师信用分（下限 0）
        if (dto.getCreditPenalty() != null && dto.getCreditPenalty() > 0) {
            PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
            if (profile != null) {
                int credit = profile.getCreditScore() == null ? 100 : profile.getCreditScore();
                profile.setCreditScore(Math.max(0, credit - dto.getCreditPenalty()));
                profileMapper.updateById(profile);
            }
        }
        return orderService.getDetail(order.getId());
    }

    /** 查询订单进入 DISPUTED 前的状态（取最近一条 DISPUTED 日志的 from_status） */
    private String findPreDisputeStatus(Long orderId) {
        List<OrderStatusLog> logs = logMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderId, orderId)
                .eq(OrderStatusLog::getToStatus, OrderStatus.DISPUTED)
                .orderByDesc(OrderStatusLog::getCreatedAt).last("LIMIT 1"));
        return logs.isEmpty() ? null : logs.get(0).getFromStatus();
    }

    // ---------- 前端契约适配 ----------

    /** 前端契约：纠纷列表，OPEN 映射为 PENDING，关联订单号与双方昵称 */
    @Override
    public List<FeDisputeListVO> listFe() {
        List<OrderDispute> disputes = disputeMapper.selectList(new LambdaQueryWrapper<OrderDispute>()
                .orderByDesc(OrderDispute::getCreatedAt));
        if (disputes.isEmpty()) {
            return List.of();
        }
        List<ShootOrder> orders = orderMapper.selectBatchIds(disputes.stream()
                .map(OrderDispute::getOrderId).distinct().toList());
        Map<Long, ShootOrder> orderMap = orders.stream()
                .collect(java.util.stream.Collectors.toMap(ShootOrder::getId, o -> o));
        Map<Long, String> clientNames = userNames(orders.stream()
                .map(ShootOrder::getClientId).distinct().toList());
        Map<Long, String> photographerNames = photographerNames(orders.stream()
                .map(ShootOrder::getPhotographerId).distinct().toList());
        return disputes.stream()
                .map(d -> {
                    ShootOrder order = orderMap.get(d.getOrderId());
                    return new FeDisputeListVO(d.getId(), d.getReasonType(), order.getOrderNo(),
                            clientNames.getOrDefault(order.getClientId(), ""),
                            photographerNames.getOrDefault(order.getPhotographerId(), ""),
                            "OPEN".equals(d.getDisputeStatus()) ? "PENDING" : d.getDisputeStatus());
                })
                .toList();
    }

    /** 前端契约：纠纷详情（举证数组 + 订单时间线 + 信用分） */
    @Override
    public FeDisputeDetailVO getDisputeDetail(Long disputeId) {
        OrderDispute dispute = disputeMapper.selectById(disputeId);
        if (dispute == null) {
            throw new ResourceNotFoundException("纠纷单不存在");
        }
        ShootOrder order = support.getOrder(dispute.getOrderId());
        PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
        List<FeStatusLogVO> statusLogs = logMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                        .eq(OrderStatusLog::getOrderId, order.getId())
                        .orderByAsc(OrderStatusLog::getCreatedAt))
                .stream()
                .map(l -> new FeStatusLogVO(l.getToStatus(), l.getRemark(),
                        l.getCreatedAt() == null ? "" : LOG_TIME.format(l.getCreatedAt())))
                .toList();
        return new FeDisputeDetailVO(dispute.getId(), dispute.getDescription(),
                Jsons.toStringList(dispute.getEvidenceUrls()), statusLogs,
                order.getTotalAmount(), order.getOrderStatus(),
                profile != null && profile.getCreditScore() != null ? profile.getCreditScore() : 100,
                "OPEN".equals(dispute.getDisputeStatus()) ? "PENDING" : dispute.getDisputeStatus());
    }

    private Map<Long, String> userNames(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(java.util.stream.Collectors.toMap(SysUser::getId, SysUser::getNickname, (a, b) -> a));
    }

    /** 摄影师 id → 关联用户昵称 */
    private Map<Long, String> photographerNames(List<Long> photographerIds) {
        if (photographerIds.isEmpty()) {
            return Map.of();
        }
        List<PhotographerProfile> profiles = profileMapper.selectBatchIds(photographerIds);
        Map<Long, String> nicknameMap = userNames(profiles.stream()
                .map(PhotographerProfile::getUserId).toList());
        return profiles.stream().collect(java.util.stream.Collectors.toMap(PhotographerProfile::getId,
                p -> nicknameMap.getOrDefault(p.getUserId(), "")));
    }
}
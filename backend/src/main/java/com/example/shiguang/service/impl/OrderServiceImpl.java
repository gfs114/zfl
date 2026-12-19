package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shiguang.common.OrderStatus;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.OrderCreateDTO;
import com.example.shiguang.entity.BookingSlot;
import com.example.shiguang.entity.OrderDispute;
import com.example.shiguang.entity.OrderPhoto;
import com.example.shiguang.entity.OrderStatusLog;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.BookingSlotMapper;
import com.example.shiguang.mapper.OrderDisputeMapper;
import com.example.shiguang.mapper.OrderPhotoMapper;
import com.example.shiguang.mapper.OrderStatusLogMapper;
import com.example.shiguang.mapper.PhotoPackageMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.ShootOrderMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.OrderListVO;
import com.example.shiguang.vo.PhotoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** 订单服务实现：覆盖下单占档、模拟托管、取消/拒单释档、接单完工与订单查询。 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final ShootOrderMapper orderMapper;
    private final BookingSlotMapper slotMapper;
    private final PhotoPackageMapper packageMapper;
    private final PhotographerProfileMapper profileMapper;
    private final SysUserMapper sysUserMapper;
    private final OrderStatusLogMapper logMapper;
    private final OrderPhotoMapper photoMapper;
    private final OrderDisputeMapper disputeMapper;
    private final OrderSupport support;

    @Override
    @Transactional
    public OrderDetailVO createOrder(OrderCreateDTO dto) {
        SysUser client = support.currentUser();

        // 校验套餐已上架
        PhotoPackage pkg = packageMapper.selectById(dto.getPackageId());
        if (pkg == null) {
            throw new ResourceNotFoundException("套餐不存在");
        }
        if (pkg.getAuditStatus() == null || pkg.getAuditStatus() != 1) {
            throw new BusinessException("该套餐未上架，暂不可预约");
        }
        // 定位档期：优先旧契约的 slotId；前端契约按「日期 + 时段」定位
        BookingSlot slot;
        if (dto.getSlotId() != null) {
            slot = slotMapper.selectById(dto.getSlotId());
        } else {
            slot = slotMapper.selectOne(new LambdaQueryWrapper<BookingSlot>()
                    .eq(BookingSlot::getPhotographerId, pkg.getPhotographerId())
                    .eq(BookingSlot::getShootDate, dto.getShootDate())
                    .eq(BookingSlot::getTimeSlot, dto.getTimeSlot()));
        }
        if (slot == null) {
            throw new ResourceNotFoundException("档期不存在");
        }
        if (!"AVAILABLE".equals(slot.getSlotStatus())) {
            throw new BusinessException(409, "该时段已被预约或不可约，请另选时段");
        }
        if (!slot.getPhotographerId().equals(pkg.getPhotographerId())) {
            throw new BusinessException("档期与套餐不属于同一摄影师");
        }

        // 写入订单快照（价格、含精修数、加修单价、返修上限，防止后续改价影响已签订单）
        ShootOrder order = new ShootOrder();
        order.setOrderNo(generateOrderNo());
        order.setClientId(client.getId());
        order.setPhotographerId(pkg.getPhotographerId());
        order.setPackageId(pkg.getId());
        order.setSlotId(slot.getId());
        order.setShootDate(slot.getShootDate());
        order.setTimeSlot(slot.getTimeSlot());
        // 前端 remark 与旧契约 clientNote 取其一作为客户备注
        order.setShootLocation(dto.getShootLocation() == null ? "" : dto.getShootLocation());
        order.setClientNote(dto.getRemark() != null ? dto.getRemark() : dto.getClientNote());
        order.setBaseAmount(pkg.getPrice());
        order.setIncludedRetouchCount(pkg.getRetouchCount());
        order.setExtraPhotoPrice(pkg.getExtraPhotoPrice());
        order.setSelectedRetouchCount(0);
        order.setExtraRetouchCount(0);
        order.setExtraFee(java.math.BigDecimal.ZERO);
        order.setTotalAmount(pkg.getPrice());
        order.setPayStatus("UNPAID");
        order.setOrderStatus(OrderStatus.PENDING_PAY);
        order.setRevisionUsed(0);
        order.setMaxRevisionTimes(pkg.getMaxRevisionTimes());
        orderMapper.insert(order);

        // 乐观锁占档：仅当仍为 AVAILABLE 且版本号匹配时才置 LOCKED 并回填 order_id
        slot.setSlotStatus("LOCKED");
        slot.setOrderId(order.getId());
        int rows = slotMapper.updateById(slot);
        if (rows == 0) {
            throw new BusinessException(409, "该时段已被其他客户预约，请另选时段");
        }
        // 建单日志（from 为 null）
        support.writeLog(order.getId(), null, OrderStatus.PENDING_PAY, "客户下单并锁定档期");
        return supportDetail(order.getId());
    }

    @Override
    @Transactional
    public OrderDetailVO pay(Long id) {
        ShootOrder order = support.getOrder(id);
        support.requireClient(order);
        if (!OrderStatus.PENDING_PAY.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持支付");
        }
        order.setPayStatus("ESCROWED");
        support.transition(order, OrderStatus.PENDING_ACCEPT, "客户完成模拟托管支付");
        return supportDetail(id);
    }

    @Override
    @Transactional
    public OrderDetailVO cancel(Long id, String reason) {
        ShootOrder order = support.getOrder(id);
        support.requireClient(order);
        if (!OrderStatus.PENDING_PAY.equals(order.getOrderStatus())
                && !OrderStatus.PENDING_ACCEPT.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持取消");
        }
        doCancel(order, "客户取消：" + reason, "USER");
        return supportDetail(id);
    }

    @Override
    @Transactional
    public OrderDetailVO accept(Long id) {
        ShootOrder order = support.getOrder(id);
        support.requirePhotographer(order);
        if (!OrderStatus.PENDING_ACCEPT.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持接单");
        }
        support.transition(order, OrderStatus.ACCEPTED, "摄影师接单");
        return supportDetail(id);
    }

    @Override
    @Transactional
    public OrderDetailVO reject(Long id, String reason) {
        ShootOrder order = support.getOrder(id);
        support.requirePhotographer(order);
        if (!OrderStatus.PENDING_ACCEPT.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持拒单");
        }
        doCancel(order, "摄影师拒单：" + reason, "PHOTOGRAPHER");
        return supportDetail(id);
    }

    @Override
    @Transactional
    public OrderDetailVO shotDone(Long id, String remark) {
        ShootOrder order = support.getOrder(id);
        support.requirePhotographer(order);
        if (!OrderStatus.ACCEPTED.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持标记拍摄完成");
        }
        support.transition(order, OrderStatus.SHOT_DONE, remark == null ? "摄影师标记线下拍摄完成" : remark);
        return supportDetail(id);
    }

    @Override
    public PageResult<OrderListVO> pageMy(String orderStatus, String keyword, long pageNum, long pageSize) {
        SysUser user = support.currentUser();
        String role = support.currentRole();
        Page<ShootOrder> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ShootOrder> wrapper = new LambdaQueryWrapper<>();
        // 按角色隔离数据：客户看自己下单、摄影师看自己接单、管理员看全平台
        if ("PHOTOGRAPHER".equals(role)) {
            PhotographerProfile profile = support.currentPhotographerProfile();
            wrapper.eq(ShootOrder::getPhotographerId, profile == null ? -1L : profile.getId());
        } else if (!"ADMIN".equals(role)) {
            wrapper.eq(ShootOrder::getClientId, user.getId());
        }
        wrapper.eq(orderStatus != null && !orderStatus.isBlank()
                        && !"ONGOING".equals(orderStatus), ShootOrder::getOrderStatus, orderStatus)
                // 前端"进行中"聚合态：待接单到返修中的全部履约状态
                .in("ONGOING".equals(orderStatus), ShootOrder::getOrderStatus,
                        java.util.List.of(OrderStatus.PENDING_ACCEPT, OrderStatus.ACCEPTED, OrderStatus.SHOT_DONE,
                                OrderStatus.SELECTING, OrderStatus.RETOUCHING, OrderStatus.REVISION_REQUESTED))
                .like(keyword != null && !keyword.isBlank(), ShootOrder::getOrderNo, keyword)
                .orderByDesc(ShootOrder::getCreatedAt);
        Page<ShootOrder> result = orderMapper.selectPage(page, wrapper);
        return PageResult.of(result, o -> toListVO(o, role));
    }

    @Override
    public OrderDetailVO getDetail(Long id) {
        ShootOrder order = support.getOrder(id);
        support.requireParticipantOrAdmin(order);
        return supportDetail(id);
    }

    /** 取消/拒单公共逻辑：置 CANCELLED、按需退款、释放档期、写日志 */
    private void doCancel(ShootOrder order, String remark, String operatorRole) {
        // 已托管的款项取消后退回
        if ("ESCROWED".equals(order.getPayStatus())) {
            order.setPayStatus("REFUNDED");
        }
        support.transition(order, OrderStatus.CANCELLED, remark);
        support.releaseSlot(order.getSlotId());
    }

    /** 组装订单详情（含时间线、照片、纠纷单） */
    private OrderDetailVO supportDetail(Long orderId) {
        ShootOrder order = orderMapper.selectById(orderId);
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrder(order);

        PhotoPackage pkg = packageMapper.selectById(order.getPackageId());
        if (pkg != null) {
            vo.setPackageTitle(pkg.getTitle());
            vo.setPackageCoverUrl(pkg.getCoverUrl());
        }
        SysUser client = sysUserMapper.selectById(order.getClientId());
        vo.setClientNickname(client == null ? "" : client.getNickname());
        PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
        if (profile != null) {
            SysUser photographer = sysUserMapper.selectById(profile.getUserId());
            vo.setPhotographerNickname(photographer == null ? "" : photographer.getNickname());
        }
        // 状态时间线
        List<OrderStatusLog> timeline = logMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderId, orderId).orderByAsc(OrderStatusLog::getCreatedAt));
        vo.setTimeline(timeline);
        // 照片列表（仅公开字段）
        List<OrderPhoto> photos = photoMapper.selectList(new LambdaQueryWrapper<OrderPhoto>()
                .eq(OrderPhoto::getOrderId, orderId).orderByAsc(OrderPhoto::getSortOrder));
        vo.setPhotos(photos.stream().map(this::toPhotoVO).toList());
        // 纠纷单（取最新一条）
        OrderDispute dispute = disputeMapper.selectOne(new LambdaQueryWrapper<OrderDispute>()
                .eq(OrderDispute::getOrderId, orderId).orderByDesc(OrderDispute::getCreatedAt).last("LIMIT 1"));
        vo.setDispute(dispute);
        return vo;
    }

    private OrderListVO toListVO(ShootOrder order, String role) {
        OrderListVO vo = new OrderListVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setPayStatus(order.getPayStatus());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setShootDate(order.getShootDate());
        vo.setTimeSlot(order.getTimeSlot());
        vo.setShootLocation(order.getShootLocation());
        vo.setRemark(order.getClientNote());
        vo.setCreatedAt(order.getCreatedAt());
        PhotoPackage pkg = packageMapper.selectById(order.getPackageId());
        if (pkg != null) {
            vo.setPackageTitle(pkg.getTitle());
            vo.setCoverUrl(pkg.getCoverUrl());
        }
        // 对方昵称：客户视角看摄影师，摄影师视角看客户
        if ("PHOTOGRAPHER".equals(role)) {
            SysUser client = sysUserMapper.selectById(order.getClientId());
            vo.setCounterpartNickname(client == null ? "" : client.getNickname());
        } else {
            PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
            if (profile != null) {
                SysUser photographer = sysUserMapper.selectById(profile.getUserId());
                vo.setCounterpartNickname(photographer == null ? "" : photographer.getNickname());
            }
        }
        return vo;
    }

    private PhotoVO toPhotoVO(OrderPhoto photo) {
        PhotoVO vo = new PhotoVO();
        vo.setId(photo.getId());
        vo.setOrderId(photo.getOrderId());
        vo.setPhotoType(photo.getPhotoType());
        vo.setParentRawId(photo.getParentRawId());
        vo.setPreviewUrl(photo.getPreviewUrl());
        vo.setIsSelected(photo.getIsSelected());
        vo.setRevisionRound(photo.getRevisionRound());
        vo.setClientComment(photo.getClientComment());
        vo.setSortOrder(photo.getSortOrder());
        vo.setCreatedAt(photo.getCreatedAt());
        return vo;
    }

    /** 生成业务订单号：SG + 时间戳 + 4 位随机数 */
    private String generateOrderNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "SG" + time + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shiguang.common.Jsons;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.AuditDTO;
import com.example.shiguang.dto.PackageAuditDTO;
import com.example.shiguang.dto.UserStatusDTO;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.OrderDisputeMapper;
import com.example.shiguang.mapper.PhotoPackageMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.ShootOrderMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.service.AdminService;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.vo.AdminOverviewVO;
import com.example.shiguang.vo.FeAdminUserVO;
import com.example.shiguang.vo.FeAuditPackageVO;
import com.example.shiguang.vo.FeAuditPhotographerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 管理员后台服务实现：看板统计、审核与用户状态管理。 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final SysUserMapper sysUserMapper;
    private final PhotographerProfileMapper profileMapper;
    private final PhotoPackageMapper packageMapper;
    private final ShootOrderMapper orderMapper;
    private final OrderDisputeMapper disputeMapper;
    private final OrderSupport support;

    @Override
    public AdminOverviewVO overview() {
        AdminOverviewVO vo = new AdminOverviewVO();
        vo.setTotalUsers(sysUserMapper.selectCount(null));
        vo.setTotalPhotographers(profileMapper.selectCount(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getAuditStatus, 1)));
        vo.setTotalOrders(orderMapper.selectCount(null));
        vo.setEscrowAmount(sumAmount("ESCROWED"));
        vo.setSettledAmount(sumAmount("SETTLED"));
        vo.setPendingPhotographerAudits(profileMapper.selectCount(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getAuditStatus, 0)));
        vo.setPendingPackageAudits(packageMapper.selectCount(
                new LambdaQueryWrapper<PhotoPackage>().eq(PhotoPackage::getAuditStatus, 0)));
        vo.setOpenDisputes(disputeMapper.selectCount(
                new LambdaQueryWrapper<com.example.shiguang.entity.OrderDispute>().eq(com.example.shiguang.entity.OrderDispute::getDisputeStatus, "OPEN")));

        // 订单各状态分布
        QueryWrapper<ShootOrder> statusQuery = new QueryWrapper<>();
        statusQuery.select("order_status AS status", "COUNT(*) AS cnt").groupBy("order_status");
        Map<String, Long> distribution = new LinkedHashMap<>();
        for (Map<String, Object> row : orderMapper.selectMaps(statusQuery)) {
            distribution.put(String.valueOf(row.get("status")), Long.parseLong(String.valueOf(row.get("cnt"))));
        }
        vo.setOrderStatusDistribution(distribution);

        // 热门风格分布（按套餐数取前 5）
        QueryWrapper<PhotoPackage> styleQuery = new QueryWrapper<>();
        styleQuery.select("style_tag AS styleTag", "COUNT(*) AS cnt").groupBy("style_tag").orderByDesc("cnt").last("LIMIT 5");
        vo.setHotStyleDistribution(packageMapper.selectMaps(styleQuery));
        return vo;
    }

    @Override
    public PageResult<PhotographerProfile> pagePhotographerAudits(Integer auditStatus, long pageNum, long pageSize) {
        Page<PhotographerProfile> page = new Page<>(pageNum, pageSize);
        Page<PhotographerProfile> result = profileMapper.selectPage(page, new LambdaQueryWrapper<PhotographerProfile>()
                .eq(auditStatus != null, PhotographerProfile::getAuditStatus, auditStatus)
                .orderByDesc(PhotographerProfile::getCreatedAt));
        return PageResult.of(result);
    }

    @Override
    public void auditPhotographer(Long id, AuditDTO dto) {
        PhotographerProfile profile = profileMapper.selectById(id);
        if (profile == null) {
            throw new ResourceNotFoundException("摄影师档案不存在");
        }
        profile.setAuditStatus(Boolean.TRUE.equals(dto.getApproved()) ? 1 : 2);
        profile.setAuditRemark(dto.getAuditRemark());
        profileMapper.updateById(profile);
    }

    @Override
    public PageResult<PhotoPackage> pagePackageAudits(Integer auditStatus, long pageNum, long pageSize) {
        Page<PhotoPackage> page = new Page<>(pageNum, pageSize);
        Page<PhotoPackage> result = packageMapper.selectPage(page, new LambdaQueryWrapper<PhotoPackage>()
                .eq(auditStatus != null, PhotoPackage::getAuditStatus, auditStatus)
                .orderByDesc(PhotoPackage::getCreatedAt));
        return PageResult.of(result);
    }

    @Override
    public void auditPackage(Long id, PackageAuditDTO dto) {
        PhotoPackage pkg = packageMapper.selectById(id);
        if (pkg == null) {
            throw new ResourceNotFoundException("套餐不存在");
        }
        pkg.setAuditStatus(dto.getAuditStatus());
        pkg.setAuditRemark(dto.getAuditRemark());
        packageMapper.updateById(pkg);
    }

    @Override
    public PageResult<SysUser> pageUsers(String role, Integer status, String keyword, long pageNum, long pageSize) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(status != null, SysUser::getStatus, status)
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getNickname, keyword));
        // 角色过滤（role_code 白名单，防注入）
        String roleCode = switch (role == null ? "" : role) {
            case "USER" -> "ROLE_USER";
            case "PHOTOGRAPHER" -> "ROLE_PHOTOGRAPHER";
            case "ADMIN" -> "ROLE_ADMIN";
            default -> null;
        };
        if (roleCode != null) {
            wrapper.inSql(SysUser::getId, "SELECT ur.user_id FROM sys_user_role ur "
                    + "JOIN sys_role r ON ur.role_id = r.id WHERE r.role_code = '" + roleCode + "'");
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> result = sysUserMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public void changeUserStatus(Long id, UserStatusDTO dto) {
        SysUser current = support.currentUser();
        if (current.getId().equals(id)) {
            throw new BusinessException("不能禁用当前管理员本人账号");
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        user.setStatus(dto.getStatus());
        sysUserMapper.updateById(user);
    }

    /** 按资金态汇总订单总额 */
    private BigDecimal sumAmount(String payStatus) {
        QueryWrapper<ShootOrder> wrapper = new QueryWrapper<>();
        wrapper.select("IFNULL(SUM(total_amount),0) AS amount").eq("pay_status", payStatus);
        List<Map<String, Object>> rows = orderMapper.selectMaps(wrapper);
        if (rows.isEmpty() || rows.get(0).get("amount") == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(String.valueOf(rows.get(0).get("amount")));
    }

    // ---------- 前端契约适配 ----------

    /** 前端契约：待审核摄影师列表，批量关联用户昵称与作品集 */
    @Override
    public List<FeAuditPhotographerVO> listPhotographerAudits() {
        List<PhotographerProfile> pending = profileMapper.selectList(new LambdaQueryWrapper<PhotographerProfile>()
                .eq(PhotographerProfile::getAuditStatus, 0)
                .orderByDesc(PhotographerProfile::getCreatedAt));
        if (pending.isEmpty()) {
            return List.of();
        }
        Map<Long, String> nicknameMap = nicknameMap(pending.stream()
                .map(PhotographerProfile::getUserId).toList());
        return pending.stream()
                .map(p -> new FeAuditPhotographerVO(p.getId(),
                        nicknameMap.getOrDefault(p.getUserId(), ""), p.getCity(), p.getStyleTags(),
                        p.getBio(), p.getEquipmentDesc(), Jsons.toStringList(p.getPortfolioUrls())))
                .toList();
    }

    /** 前端契约：审核台套餐列表（待审 0 + 在售 1，供审核与强制下架） */
    @Override
    public List<FeAuditPackageVO> listPackageAudits() {
        List<PhotoPackage> packages = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                .in(PhotoPackage::getAuditStatus, 0, 1)
                .orderByDesc(PhotoPackage::getCreatedAt));
        if (packages.isEmpty()) {
            return List.of();
        }
        Map<Long, String> ownerNames = photographerNames(packages.stream()
                .map(PhotoPackage::getPhotographerId).distinct().toList());
        return packages.stream()
                .map(pkg -> new FeAuditPackageVO(pkg.getId(), pkg.getTitle(),
                        ownerNames.getOrDefault(pkg.getPhotographerId(), ""), pkg.getStyleTag(),
                        pkg.getPrice(), pkg.getRetouchCount(), pkg.getMaxRevisionTimes(),
                        pkg.getAuditStatus() != null && pkg.getAuditStatus() == 1 ? 1 : 0))
                .toList();
    }

    /** 前端契约：用户列表，role_code 去前缀转英文标识 */
    @Override
    public PageResult<FeAdminUserVO> pageUsersFe(String keyword, long pageNum, long pageSize) {
        PageResult<SysUser> result = pageUsers(null, null, keyword, pageNum, pageSize);
        List<FeAdminUserVO> records = result.getList().stream().map(user -> {
            String role = sysUserMapper.findRolesByUserId(user.getId()).stream()
                    .findFirst().map(r -> r.getRoleCode().replace("ROLE_", ""))
                    .orElse("USER");
            return new FeAdminUserVO(user.getId(), user.getUsername(), user.getNickname(), role,
                    user.getPhone(),
                    user.getCreatedAt() == null ? "" : user.getCreatedAt()
                            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    user.getStatus());
        }).toList();
        PageResult<FeAdminUserVO> body = new PageResult<>();
        body.setList(records);
        body.setTotal(result.getTotal());
        body.setPageNum(result.getPageNum());
        body.setPageSize(result.getPageSize());
        body.setPages(result.getPages());
        return body;
    }

    /** 前端契约：账号启停一键切换（复用本人禁用保护） */
    @Override
    public void toggleUser(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        UserStatusDTO dto = new UserStatusDTO();
        dto.setStatus(user.getStatus() != null && user.getStatus() == 1 ? 0 : 1);
        changeUserStatus(id, dto);
    }

    private Map<Long, String> nicknameMap(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(java.util.stream.Collectors.toMap(SysUser::getId, SysUser::getNickname, (a, b) -> a));
    }

    /** 摄影师 id → 关联用户昵称 */
    private Map<Long, String> photographerNames(List<Long> photographerIds) {
        List<PhotographerProfile> profiles = profileMapper.selectBatchIds(photographerIds);
        if (profiles.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> nicknameMap = nicknameMap(profiles.stream()
                .map(PhotographerProfile::getUserId).toList());
        return profiles.stream().collect(java.util.stream.Collectors.toMap(PhotographerProfile::getId,
                p -> nicknameMap.getOrDefault(p.getUserId(), "")));
    }
}
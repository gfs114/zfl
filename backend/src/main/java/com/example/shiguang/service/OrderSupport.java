package com.example.shiguang.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shiguang.entity.BookingSlot;
import com.example.shiguang.entity.OrderStatusLog;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.BookingSlotMapper;
import com.example.shiguang.mapper.OrderStatusLogMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.ShootOrderMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 订单共享支撑组件：统一封装「当前用户、归属校验、状态流转+日志、档期释放」等被多个业务服复用的逻辑。
 * 本组件方法不加 @Transactional，由调用方业务方法开启事务（默认 REQUIRED 传播，加入同一事务）。
 */
@Component
@RequiredArgsConstructor
public class OrderSupport {

    private final ShootOrderMapper orderMapper;
    private final BookingSlotMapper slotMapper;
    private final OrderStatusLogMapper logMapper;
    private final SysUserMapper sysUserMapper;
    private final PhotographerProfileMapper profileMapper;

    /** 当前登录用户实体 */
    public SysUser currentUser() {
        String username = SecurityUtil.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        return user;
    }

    /** 当前用户的摄影师档案（非摄影师返回 null） */
    public PhotographerProfile currentPhotographerProfile() {
        SysUser user = currentUser();
        return profileMapper.selectOne(new LambdaQueryWrapper<PhotographerProfile>()
                .eq(PhotographerProfile::getUserId, user.getId()));
    }

    /** 当前角色标识（USER / PHOTOGRAPHER / ADMIN） */
    public String currentRole() {
        if (SecurityUtil.hasRole("ADMIN")) {
            return "ADMIN";
        }
        if (SecurityUtil.hasRole("PHOTOGRAPHER")) {
            return "PHOTOGRAPHER";
        }
        return "USER";
    }

    /** 按 id 取订单，不存在抛 404 */
    public ShootOrder getOrder(Long id) {
        ShootOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new ResourceNotFoundException("订单不存在");
        }
        return order;
    }

    /** 校验当前用户是订单客户，否则 403 */
    public void requireClient(ShootOrder order) {
        if (!order.getClientId().equals(currentUser().getId())) {
            throw new BusinessException(403, "无权操作他人的订单");
        }
    }

    /** 校验当前用户是订单承接摄影师，否则 403 */
    public void requirePhotographer(ShootOrder order) {
        PhotographerProfile profile = currentPhotographerProfile();
        if (profile == null || !order.getPhotographerId().equals(profile.getId())) {
            throw new BusinessException(403, "无权操作他人的订单");
        }
    }

    /** 校验当前用户是订单客户 / 承接摄影师 / 管理员之一，否则 403 */
    public void requireParticipantOrAdmin(ShootOrder order) {
        if (SecurityUtil.hasRole("ADMIN")) {
            return;
        }
        SysUser user = currentUser();
        if (order.getClientId().equals(user.getId())) {
            return;
        }
        PhotographerProfile profile = currentPhotographerProfile();
        if (profile != null && order.getPhotographerId().equals(profile.getId())) {
            return;
        }
        throw new BusinessException(403, "无权访问该订单");
    }

    /**
     * 订单状态流转：更新订单状态（@Version 乐观锁防并发篡改）并写状态日志。
     * 乐观锁更新影响行数为 0 说明订单已被并发修改，抛 409 提示刷新。
     */
    public void transition(ShootOrder order, String toStatus, String remark) {
        String from = order.getOrderStatus();
        order.setOrderStatus(toStatus);
        int rows = orderMapper.updateById(order);
        if (rows == 0) {
            throw new BusinessException(409, "订单状态已变化，请刷新后重试");
        }
        writeLog(order.getId(), from, toStatus, remark);
    }

    /** 写订单状态流转日志 */
    public void writeLog(Long orderId, String fromStatus, String toStatus, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setOperatorId(currentUser().getId());
        log.setOperatorRole(currentRole());
        log.setRemark(remark);
        logMapper.insert(log);
    }

    /** 释放档期：恢复 AVAILABLE 并清空 order_id（取消/拒单/拍摄前仲裁退款时调用） */
    public void releaseSlot(Long slotId) {
        if (slotId == null) {
            return;
        }
        BookingSlot slot = slotMapper.selectById(slotId);
        if (slot == null) {
            return;
        }
        slot.setSlotStatus("AVAILABLE");
        slot.setOrderId(null);
        slotMapper.updateById(slot);
    }
}
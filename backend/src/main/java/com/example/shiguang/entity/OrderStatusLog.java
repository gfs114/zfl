package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单状态流转日志表：支撑时间线展示与仲裁举证。只增不改，不做逻辑删除。
 */
@Data
@TableName("order_status_logs")
public class OrderStatusLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 shoot_orders.id */
    private Long orderId;

    /** 变更前状态（建单时为 NULL） */
    private String fromStatus;

    /** 变更后状态 */
    private String toStatus;

    /** 操作人 sys_user.id */
    private Long operatorId;

    /** 操作人角色（USER / PHOTOGRAPHER / ADMIN） */
    private String operatorRole;

    /** 节点备注（加片明细、返修原因、拒单说明、仲裁结论等） */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
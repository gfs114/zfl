package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单纠纷申诉与仲裁表。不做逻辑删除，走状态流转。
 * evidenceUrls 为 JSON 数组字符串，由 Service 层与 List&lt;String&gt; 互转。
 */
@Data
@TableName("order_disputes")
public class OrderDispute {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 shoot_orders.id */
    private Long orderId;

    /** 申诉发起人 sys_user.id */
    private Long applicantId;

    /** 发起角色（USER / PHOTOGRAPHER） */
    private String applicantRole;

    /** 原因类型：NO_SHOW / DELIVERY_DELAY / QUALITY_MISMATCH / OTHER */
    private String reasonType;

    private String description;

    /** 举证截图 URL 数组（JSON 字符串） */
    private String evidenceUrls;

    /** 状态：OPEN 待仲裁 / RESOLVED 裁决退款 / REJECTED 驳回申诉 */
    private String disputeStatus;

    /** 管理员裁定退款金额 */
    private BigDecimal refundAmount;

    /** 扣除摄影师信用分（0-30） */
    private Integer creditPenalty;

    /** 管理员仲裁书/处理说明 */
    private String arbitrationResult;

    /** 经办管理员 sys_user.id */
    private Long handlerAdminId;

    /** 裁决时间 */
    private LocalDateTime handledAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
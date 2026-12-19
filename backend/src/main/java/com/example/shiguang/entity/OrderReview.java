package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单评价表：一单限评一次（order_id 唯一），验收后客户星级与标签评价。
 */
@Data
@TableName("order_reviews")
public class OrderReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 shoot_orders.id（唯一） */
    private Long orderId;

    /** 评价客户 sys_user.id */
    private Long clientId;

    /** 被评摄影师 photographer_profiles.id */
    private Long photographerId;

    /** 评分 1-5 */
    private Integer rating;

    /** 快捷评价标签（逗号分隔） */
    private String tags;

    private String content;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 摄影师认证档案表（一对一扩展 sys_user）。
 * portfolioUrls 为 JSON 数组字符串，由 Service 层用 Jackson 3 与 List&lt;String&gt; 互转，
 * 避免 MyBatis-Plus JacksonTypeHandler 与 Spring Boot 4 Jackson 3 的兼容问题。
 */
@Data
@TableName("photographer_profiles")
public class PhotographerProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 sys_user.id（唯一） */
    private Long userId;

    private String city;

    /** 擅长风格，逗号分隔，如 日系,胶片,毕业照 */
    private String styleTags;

    private String bio;

    private String equipmentDesc;

    private String coverUrl;

    /** 代表作图片 URL 数组（JSON 字符串） */
    private String portfolioUrls;

    /** 资质审核状态：0 待审核 / 1 已通过 / 2 已驳回 */
    private Integer auditStatus;

    private String auditRemark;

    /** 累计完成订单数 */
    private Integer completedOrders;

    /** 综合均分 */
    private BigDecimal avgRating;

    /** 平台信用分（初始 100） */
    private Integer creditScore;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
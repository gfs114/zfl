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
 * 约拍套餐表：定价、含精修张数、超额加修单价、返修上限。
 */
@Data
@TableName("photo_packages")
public class PhotoPackage {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 photographer_profiles.id */
    private Long photographerId;

    private String title;

    /** 主风格标签（单选，便于筛选统计） */
    private String styleTag;

    /** 套餐基础价格（元） */
    private BigDecimal price;

    /** 拍摄时长（小时） */
    private BigDecimal durationHours;

    /** 保底交付底片数量 */
    private Integer rawPhotoCount;

    /** 套餐包含精修张数 */
    private Integer retouchCount;

    /** 超出套餐精修单价（元/张） */
    private BigDecimal extraPhotoPrice;

    /** 允许免费返修次数上限 */
    private Integer maxRevisionTimes;

    private String description;

    private String coverUrl;

    /** 状态：0 待审核 / 1 已上架 / 2 已驳回 / 3 已下架 */
    private Integer auditStatus;

    private String auditRemark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
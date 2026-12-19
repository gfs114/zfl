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
 * 订单底片与精修成片记录。
 * 绑定私有原图 file_info.id + 防白嫖水印预览图 URL + 选片标记 + 返修轮次。
 */
@Data
@TableName("order_photos")
public class OrderPhoto {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 shoot_orders.id */
    private Long orderId;

    /** 类型：RAW 底片 / RETOUCHED 精修成片 */
    private String photoType;

    /** 精修成片对应的底片 id（底片为 NULL） */
    private Long parentRawId;

    /** 高清无水印原图 file_info.id（私有目录保护） */
    private Long originalFileId;

    /** 带水印预览图 URL */
    private String previewUrl;

    /** 仅 RAW 有效：1 已被客户选中进入精修 / 0 未选 */
    private Integer isSelected;

    /** 仅 RETOUCHED 有效：成片轮次（初版 1，返修递增） */
    private Integer revisionRound;

    /** 客户针对该张照片的修图要求或返修备注 */
    private String clientComment;

    /** 展示顺序 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
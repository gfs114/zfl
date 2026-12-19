package com.example.shiguang.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单照片展示。
 * 不包含 originalFileId / filePath 等私有原图信息，防止私有路径外泄。
 */
@Data
public class PhotoVO {

    private Long id;

    private Long orderId;

    /** RAW 底片 / RETOUCHED 精修 */
    private String photoType;

    private Long parentRawId;

    /** 带水印预览图 URL */
    private String previewUrl;

    private Integer isSelected;

    private Integer revisionRound;

    private String clientComment;

    private Integer sortOrder;

    private LocalDateTime createdAt;
}
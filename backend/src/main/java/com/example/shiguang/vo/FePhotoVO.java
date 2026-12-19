package com.example.shiguang.vo;

/**
 * 前端契约订单照片：phase 对应后端 photoType（RAW/FINAL），
 * photoName 前端用于展示，按序号生成
 */
public record FePhotoVO(
        Long id,
        String photoName,
        String previewUrl,
        String phase,
        Boolean selected,
        String remark,
        Integer revisionRound
) {
}
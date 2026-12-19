package com.example.shiguang.vo;

import java.math.BigDecimal;

/**
 * 前端契约摄影师端套餐行：onShelf 由 auditStatus 推导（1=在售），
 * extraPrice 对应后端 extraPhotoPrice
 */
public record FeStudioPackageVO(
        Long id,
        String title,
        String styleTag,
        BigDecimal price,
        BigDecimal durationHours,
        Integer retouchCount,
        BigDecimal extraPrice,
        Integer maxRevisionTimes,
        Integer onShelf,
        Integer auditStatus,
        String auditRemark
) {
}
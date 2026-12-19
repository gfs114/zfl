package com.example.shiguang.vo;

import java.math.BigDecimal;

/**
 * 前端契约审核台套餐行：photographerName 为所属摄影师昵称，onShelf 由 auditStatus 推导
 */
public record FeAuditPackageVO(
        Long id,
        String title,
        String photographerName,
        String styleTag,
        BigDecimal price,
        Integer retouchCount,
        Integer maxRevisionTimes,
        Integer onShelf
) {
}
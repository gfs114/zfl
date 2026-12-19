package com.example.shiguang.vo;

import java.math.BigDecimal;

/**
 * 前端契约订单列表行：photographerName / clientName 按视角取对方昵称，
 * 前端客户列表读 photographerName、摄影师列表读 clientName。
 */
public record FeOrderListVO(
        Long id,
        String orderNo,
        String packageTitle,
        String photographerName,
        String clientName,
        String shootDate,
        String timeSlot,
        BigDecimal totalAmount,
        String orderStatus,
        String remark
) {
}
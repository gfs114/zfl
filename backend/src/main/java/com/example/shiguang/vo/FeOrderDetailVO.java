package com.example.shiguang.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 前端契约订单详情：快照金额、返修进度、评价标记与状态时间线平铺展示
 */
public record FeOrderDetailVO(
        Long id,
        String orderNo,
        String packageTitle,
        String shootDate,
        String timeSlot,
        String photographerName,
        String clientName,
        String orderStatus,
        BigDecimal baseAmount,
        BigDecimal extraFee,
        Integer extraRetouchCount,
        BigDecimal totalAmount,
        Integer revisionUsed,
        Integer maxRevisionTimes,
        Integer retouchCount,
        BigDecimal extraPrice,
        Integer revisionRound,
        Boolean reviewed,
        String remark,
        List<FeStatusLogVO> statusLogs
) {
}
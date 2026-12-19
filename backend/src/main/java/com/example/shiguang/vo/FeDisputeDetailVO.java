package com.example.shiguang.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 前端契约纠纷详情：申诉描述 + 举证 + 订单时间线 + 仲裁要素
 */
public record FeDisputeDetailVO(
        Long id,
        String description,
        List<String> evidenceUrls,
        List<FeStatusLogVO> statusLogs,
        BigDecimal totalAmount,
        String orderStatus,
        Integer photographerCredit,
        String disputeStatus
) {
}
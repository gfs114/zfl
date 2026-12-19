package com.example.shiguang.vo;

/**
 * 前端契约纠纷列表行：disputeType 对应后端 reasonType
 */
public record FeDisputeListVO(
        Long id,
        String disputeType,
        String orderNo,
        String clientName,
        String photographerName,
        String disputeStatus
) {
}
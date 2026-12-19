package com.example.shiguang.vo;

/**
 * 前端契约扁平档期：{shootDate, timeSlot, slotStatus}，
 * 未放档的时段不返回记录，前端按"未开放"渲染
 */
public record FeSlotVO(
        String shootDate,
        String timeSlot,
        String slotStatus
) {
}
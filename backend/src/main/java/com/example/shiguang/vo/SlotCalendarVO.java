package com.example.shiguang.vo;

import lombok.Data;

import java.time.LocalDate;

/** 某摄影师某日的固定时段档期状态（上午/下午）。 */
@Data
public class SlotCalendarVO {

    private LocalDate date;

    /** 上午时段（无记录则为 null，表示未放档） */
    private SlotItem morning;

    /** 下午时段 */
    private SlotItem afternoon;

    /** 单时段状态。 */
    @Data
    public static class SlotItem {
        private Long slotId;
        /** AVAILABLE 可约 / LOCKED 已锁定 / BLOCKED 不可约 */
        private String status;
    }
}
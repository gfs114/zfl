package com.example.shiguang.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/** 批量开放/屏蔽档期请求。 */
@Data
public class SlotBatchDTO {

    @NotEmpty(message = "日期列表不能为空")
    private List<LocalDate> dates;

    @NotEmpty(message = "时段列表不能为空")
    private List<@Pattern(regexp = "MORNING|AFTERNOON", message = "时段仅支持 MORNING/AFTERNOON") String> timeSlots;

    @NotEmpty(message = "档期状态不能为空")
    @Pattern(regexp = "AVAILABLE|BLOCKED", message = "批量操作仅支持 AVAILABLE/BLOCKED")
    private String slotStatus;
}
package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 前端契约档期单格操作：BLOCK 自留 / OPEN 开放
 */
public record FeSlotActionRequest(

        @NotBlank(message = "日期不能为空")
        String shootDate,

        @NotBlank(message = "时段不能为空")
        @Pattern(regexp = "MORNING|AFTERNOON", message = "时段仅支持 MORNING/AFTERNOON")
        String timeSlot,

        @NotBlank(message = "操作类型不能为空")
        @Pattern(regexp = "BLOCK|OPEN", message = "操作类型不合法")
        String action
) {
}
package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 前端契约批量放档请求：日期范围内上午/下午全部开放
 */
public record FeSlotBatchRequest(

        @NotBlank(message = "开始日期不能为空")
        String startDate,

        @NotBlank(message = "结束日期不能为空")
        String endDate
) {
}
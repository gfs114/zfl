package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * 前端契约仲裁请求：result 为 REFUND_FULL / REFUND_PART / REJECT，
 * 由适配层映射为后端 ArbitrateDTO 的 decision + refundAmount
 */
public record FeArbitrateRequest(

        @NotBlank(message = "请选择仲裁结论")
        @Pattern(regexp = "REFUND_FULL|REFUND_PART|REJECT", message = "仲裁结论不合法")
        String result,

        /** 部分退款时的退款金额 */
        BigDecimal refundAmount,

        Integer deductCredit,

        @NotBlank(message = "请填写仲裁意见")
        String remark
) {
}
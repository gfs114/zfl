package com.example.shiguang.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 管理员仲裁请求。 */
@Data
public class ArbitrateDTO {

    /** 裁决结论：REFUND 退款 / REJECT 驳回申诉 */
    @NotBlank(message = "裁决结论不能为空")
    @Pattern(regexp = "REFUND|REJECT", message = "裁决结论仅支持 REFUND/REJECT")
    private String decision;

    /** 退款金额（需 0 <= amount <= 订单总额，服务端复核） */
    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.00", message = "退款金额不能为负")
    private BigDecimal refundAmount;

    /** 扣除摄影师信用分（0-30） */
    @NotNull(message = "信用分扣减不能为空")
    @Min(value = 0, message = "信用分扣减不能小于0")
    @Max(value = 30, message = "信用分扣减不能超过30")
    private Integer creditPenalty;

    @NotBlank(message = "仲裁说明不能为空")
    @Size(max = 1000, message = "仲裁说明长度不能超过1000")
    private String arbitrationResult;
}
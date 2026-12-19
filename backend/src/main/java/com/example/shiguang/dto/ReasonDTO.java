package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 带原因的操作请求（客户取消订单 / 摄影师拒单）。 */
@Data
public class ReasonDTO {

    @NotBlank(message = "原因不能为空")
    @Size(max = 300, message = "原因长度不能超过300")
    private String reason;
}
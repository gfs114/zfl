package com.example.shiguang.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 前端契约审核请求：pass 通过/驳回，驳回时 remark 必填（Service 层校验）
 */
public record FeAuditRequest(

        @NotNull(message = "审核结论不能为空")
        Boolean pass,

        @Size(max = 300, message = "审核意见长度不能超过300")
        String remark
) {
}
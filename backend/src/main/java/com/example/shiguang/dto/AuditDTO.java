package com.example.shiguang.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 管理员审核摄影师资质请求。 */
@Data
public class AuditDTO {

    /** 是否通过（true 通过 / false 驳回） */
    @NotNull(message = "请明确审核结论")
    private Boolean approved;

    @Size(max = 300, message = "审核意见长度不能超过300")
    private String auditRemark;
}
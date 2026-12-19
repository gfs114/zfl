package com.example.shiguang.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 管理员审核套餐请求（上架/驳回/强制下架）。 */
@Data
public class PackageAuditDTO {

    /** 目标状态：1 上架 / 2 驳回 / 3 下架 */
    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "审核状态仅支持1/2/3")
    @Max(value = 3, message = "审核状态仅支持1/2/3")
    private Integer auditStatus;

    @Size(max = 300, message = "审核意见长度不能超过300")
    private String auditRemark;
}
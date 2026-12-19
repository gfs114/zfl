package com.example.shiguang.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 管理员启用/禁用用户请求。 */
@Data
public class UserStatusDTO {

    /** 状态：1 启用 / 0 禁用 */
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态仅支持0/1")
    @Max(value = 1, message = "状态仅支持0/1")
    private Integer status;
}
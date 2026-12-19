package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 注册请求：支持注册普通客户或申请成为摄影师。 */
@Data
public class RegisterDTO {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "用户名需为3-20位字母、数字或下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需为6-32位")
    private String password;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过50")
    private String nickname;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 注册角色：USER 普通客户 / PHOTOGRAPHER 摄影师入驻（前端契约字段） */
    @Pattern(regexp = "USER|PHOTOGRAPHER", message = "注册角色不合法")
    private String role;

    /** 是否注册为摄影师（旧契约字段，role 缺失时兜底使用） */
    private Boolean registerAsPhotographer;
}
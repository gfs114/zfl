package com.example.shiguang.vo;

import lombok.Data;

import java.util.List;

/** 登录响应（契约文档 4.1）。 */
@Data
public class LoginVO {

    private String token;

    private Long userId;

    private String username;

    private String nickname;

    /** 角色标识（USER / PHOTOGRAPHER / ADMIN） */
    private String role;

    /** Spring Security 权限（ROLE_USER 等） */
    private List<String> authorities;

    /** 摄影师档案 id（非摄影师为 null） */
    private Long photographerId;

    /** 摄影师审核状态（非摄影师为 null） */
    private Integer auditStatus;
}
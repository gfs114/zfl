package com.example.shiguang.vo;

import lombok.Data;

import java.util.List;

/** 当前登录用户信息（/api/auth/me）。 */
@Data
public class UserInfoVO {

    private Long userId;

    private String username;

    private String nickname;

    private String phone;

    private String email;

    private String avatarUrl;

    private String role;

    private List<String> authorities;

    private Long photographerId;

    private Integer auditStatus;
}
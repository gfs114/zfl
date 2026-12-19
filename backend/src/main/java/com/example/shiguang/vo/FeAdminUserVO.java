package com.example.shiguang.vo;

/**
 * 前端契约管理端用户行：role 为英文标识（USER/PHOTOGRAPHER/ADMIN），不暴露密码密文
 */
public record FeAdminUserVO(
        Long id,
        String username,
        String nickname,
        String role,
        String phone,
        String createdAt,
        Integer status
) {
}
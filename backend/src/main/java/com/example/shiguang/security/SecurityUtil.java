package com.example.shiguang.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * 当前登录用户工具：从 SecurityContextHolder 读取认证信息。
 * 用于 Service 层做归属/越权校验（对齐实验三 CurrentUserUtil 思路）。
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /** 当前登录用户名；未登录返回 null */
    public static String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getName();
    }

    /** 当前用户权限列表（ROLE_USER 等） */
    public static List<String> getAuthorities() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return List.of();
        }
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    /** 是否拥有指定角色（自动补 ROLE_ 前缀判断） */
    public static boolean hasRole(String role) {
        String target = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return getAuthorities().contains(target);
    }
}
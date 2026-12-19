package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.dto.LoginDTO;
import com.example.shiguang.dto.PasswordDTO;
import com.example.shiguang.dto.RegisterDTO;
import com.example.shiguang.service.AuthService;
import com.example.shiguang.vo.LoginVO;
import com.example.shiguang.vo.UserInfoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 认证与个人中心：注册、登录、当前用户、修改密码。 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public JsonResult<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return JsonResult.success("注册成功");
    }

    @PostMapping("/login")
    public JsonResult<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return JsonResult.success("登录成功", authService.login(dto));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<UserInfoVO> me() {
        return JsonResult.success("获取用户信息成功", authService.me());
    }

    @PutMapping("/password")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        authService.changePassword(dto);
        return JsonResult.success("密码修改成功");
    }

    /**
     * 客户申请成为独立摄影师：切换角色 + 创建待审核档案 + 重签 JWT，
     * 返回新登录态（token/role/photographerId），前端据此刷新本地存储。
     */
    @PostMapping("/apply-photographer")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<LoginVO> applyPhotographer(
            @Valid @RequestBody com.example.shiguang.dto.ApplyPhotographerDTO dto) {
        return JsonResult.success("申请成功，请在认证档案页完善资质并等待平台审核",
                authService.applyPhotographer(dto));
    }
}
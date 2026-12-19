package com.example.shiguang.service;

import com.example.shiguang.dto.ApplyPhotographerDTO;
import com.example.shiguang.dto.LoginDTO;
import com.example.shiguang.dto.PasswordDTO;
import com.example.shiguang.dto.RegisterDTO;
import com.example.shiguang.vo.LoginVO;
import com.example.shiguang.vo.UserInfoVO;

/** 认证与个人中心服务。 */
public interface AuthService {

    /** 注册客户或摄影师（摄影师同步创建待审档案骨架） */
    void register(RegisterDTO dto);

    /** 登录并签发 JWT，返回 LoginVO */
    LoginVO login(LoginDTO dto);

    /** 获取当前登录用户信息 */
    UserInfoVO me();

    /** 校验旧密码后修改密码 */
    void changePassword(PasswordDTO dto);

    /** 客户申请成为独立摄影师：切换角色 + 创建待审档案 + 重签 JWT，返回新登录态 */
    LoginVO applyPhotographer(ApplyPhotographerDTO dto);
}
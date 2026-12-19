package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shiguang.dto.ApplyPhotographerDTO;
import com.example.shiguang.dto.LoginDTO;
import com.example.shiguang.dto.PasswordDTO;
import com.example.shiguang.dto.RegisterDTO;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.SysRole;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.security.JwtUtils;
import com.example.shiguang.security.SecurityUtil;
import com.example.shiguang.service.AuthService;
import com.example.shiguang.vo.LoginVO;
import com.example.shiguang.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** 认证服务实现：注册、登录签发 Token、当前用户、修改密码。 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final PhotographerProfileMapper photographerProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        // 用户名唯一性校验
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        if (count != null && count > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setStatus(1);
        sysUserMapper.insert(user);

        // 前端按 role 字段注册；旧调用方按 registerAsPhotographer 布尔注册，两者取其一
        boolean asPhotographer = dto.getRole() != null
                ? "PHOTOGRAPHER".equals(dto.getRole())
                : Boolean.TRUE.equals(dto.getRegisterAsPhotographer());
        // 分配角色：摄影师需额外创建待审核档案骨架
        sysUserMapper.assignRole(user.getId(), asPhotographer ? "ROLE_PHOTOGRAPHER" : "ROLE_USER");
        if (asPhotographer) {
            PhotographerProfile profile = new PhotographerProfile();
            profile.setUserId(user.getId());
            profile.setCity("");
            profile.setStyleTags("");
            profile.setAuditStatus(0);
            profile.setCompletedOrders(0);
            profile.setAvgRating(new BigDecimal("5.00"));
            profile.setCreditScore(100);
            photographerProfileMapper.insert(profile);
        }
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtUtils.generateToken(userDetails);

            List<String> authorities = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority).toList();
            SysUser user = getByUsername(dto.getUsername());

            LoginVO vo = new LoginVO();
            vo.setToken(token);
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAuthorities(authorities);
            vo.setRole(resolveRole(authorities));
            fillPhotographerInfo(user.getId(), vo::setPhotographerId, vo::setAuditStatus);
            return vo;
        } catch (Exception e) {
            // 统一提示，避免账号枚举
            throw new BusinessException(401, "用户名或密码错误");
        }
    }

    @Override
    public UserInfoVO me() {
        SysUser user = currentUser();
        List<String> authorities = SecurityUtil.getAuthorities();
        UserInfoVO vo = new UserInfoVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setAuthorities(authorities);
        vo.setRole(resolveRole(authorities));
        fillPhotographerInfo(user.getId(), vo::setPhotographerId, vo::setAuditStatus);
        return vo;
    }

    @Override
    public void changePassword(PasswordDTO dto) {
        SysUser user = currentUser();
        // 校验旧密码（BCrypt 明文与密文比对）
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("旧密码不正确");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    private SysUser currentUser() {
        String username = SecurityUtil.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = getByUsername(username);
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        return user;
    }

    private SysUser getByUsername(String username) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
    }

    /** 从权限列表推导角色标识 */
    private String resolveRole(List<String> authorities) {
        if (authorities.contains("ROLE_ADMIN")) {
            return "ADMIN";
        }
        if (authorities.contains("ROLE_PHOTOGRAPHER")) {
            return "PHOTOGRAPHER";
        }
        return "USER";
    }

    /** 填充摄影师档案 id 与审核状态（非摄影师则为 null） */
    private void fillPhotographerInfo(Long userId,
                                      java.util.function.Consumer<Long> idSetter,
                                      java.util.function.Consumer<Integer> statusSetter) {
        PhotographerProfile profile = photographerProfileMapper.selectOne(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getUserId, userId));
        if (profile != null) {
            idSetter.accept(profile.getId());
            statusSetter.accept(profile.getAuditStatus());
        }
    }

    /**
     * 客户申请成为独立摄影师：单事务完成角色切换（USER→PHOTOGRAPHER）+
     * 创建待审核档案骨架（可携带基础资料），并按新角色重签 JWT。
     * 与注册时选择摄影师的口径一致：档案审核通过前不进大厅，可在工作台继续完善。
     */
    @Override
    @Transactional
    public LoginVO applyPhotographer(ApplyPhotographerDTO dto) {
        String username = SecurityUtil.getCurrentUsername();
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        // 角色前置校验：仅普通客户可申请
        List<String> roleCodes = sysUserMapper.findRolesByUserId(user.getId()).stream()
                .map(SysRole::getRoleCode).toList();
        if (roleCodes.contains("ROLE_PHOTOGRAPHER")) {
            throw new BusinessException(409, "您已是摄影师，无需重复申请");
        }
        if (!roleCodes.contains("ROLE_USER")) {
            throw new BusinessException(403, "当前账号不支持该申请");
        }
        // 历史档案（含被驳回）不允许重建，引导到认证档案页重新提交
        Long profileCount = photographerProfileMapper.selectCount(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getUserId, user.getId()));
        if (profileCount != null && profileCount > 0) {
            throw new BusinessException(409, "已有摄影师档案，请在认证档案页重新提交审核");
        }
        // 角色切换：清空旧关联后写入摄影师角色
        sysUserMapper.removeRolesByUserId(user.getId());
        sysUserMapper.assignRole(user.getId(), "ROLE_PHOTOGRAPHER");
        // 待审档案骨架，可携带申请时填写的基础资料
        PhotographerProfile profile = new PhotographerProfile();
        profile.setUserId(user.getId());
        profile.setCity(dto.city() == null ? "" : dto.city());
        profile.setStyleTags(dto.styleTags() == null ? "" : dto.styleTags());
        profile.setBio(dto.bio());
        profile.setEquipmentDesc(dto.equipmentDesc());
        profile.setAuditStatus(0);
        profile.setCompletedOrders(0);
        profile.setAvgRating(new BigDecimal("5.00"));
        profile.setCreditScore(100);
        photographerProfileMapper.insert(profile);
        // 角色已变更，按新角色重签 JWT 并返回新登录态供前端刷新本地存储
        UserDetails newUserDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername()).password("").authorities("ROLE_PHOTOGRAPHER").build();
        String token = jwtUtils.generateToken(newUserDetails);
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole("PHOTOGRAPHER");
        vo.setAuthorities(List.of("ROLE_PHOTOGRAPHER"));
        vo.setPhotographerId(profile.getId());
        vo.setAuditStatus(0);
        return vo;
    }
}

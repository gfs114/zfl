package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * RBAC 角色字典表：预置 ROLE_USER / ROLE_PHOTOGRAPHER / ROLE_ADMIN。
 */
@Data
@TableName("sys_role")
public class SysRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String roleName;

    /** 角色编码（唯一），如 ROLE_USER */
    private String roleCode;
}
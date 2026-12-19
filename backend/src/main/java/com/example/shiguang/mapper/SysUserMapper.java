package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.SysRole;
import com.example.shiguang.entity.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户表 Mapper（对齐第 15 讲讲义写法）：继承 BaseMapper 获得基础 CRUD，
 * 另含按用户查角色、为用户分配角色两个自定义 SQL（注意 SQL 内空格不能少）。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 通过 user_role 关联查询某用户的全部角色 */
    @Select("SELECT r.* FROM sys_role r " +
            "INNER JOIN sys_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<SysRole> findRolesByUserId(Long userId);

    /** 按角色编码为用户分配角色（写入 user_role 关联） */
    @Insert("INSERT INTO sys_user_role (user_id, role_id) " +
            "SELECT #{userId}, id FROM sys_role WHERE role_code = #{roleCode}")
    int assignRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);

    /** 清空用户的全部角色关联（角色切换前调用，配合 assignRole 完成变更） */
    @org.apache.ibatis.annotations.Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int removeRolesByUserId(@Param("userId") Long userId);
}
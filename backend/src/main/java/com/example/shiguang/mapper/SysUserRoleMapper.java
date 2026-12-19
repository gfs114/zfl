package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/** 用户角色关联表 Mapper：基础 CRUD 即可。 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
}
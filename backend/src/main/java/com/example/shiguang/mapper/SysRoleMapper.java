package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

/** 角色表 Mapper：基础 CRUD 即可。 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
}
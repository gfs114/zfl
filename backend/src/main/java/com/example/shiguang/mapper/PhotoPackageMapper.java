package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.PhotoPackage;
import org.apache.ibatis.annotations.Mapper;

/** 套餐表 Mapper：基础 CRUD + 条件构造器查询。 */
@Mapper
public interface PhotoPackageMapper extends BaseMapper<PhotoPackage> {
}
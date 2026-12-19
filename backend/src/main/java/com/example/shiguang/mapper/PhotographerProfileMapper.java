package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.PhotographerProfile;
import org.apache.ibatis.annotations.Mapper;

/** 摄影师档案表 Mapper：基础 CRUD + 条件构造器查询。 */
@Mapper
public interface PhotographerProfileMapper extends BaseMapper<PhotographerProfile> {
}
package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.OrderPhoto;
import org.apache.ibatis.annotations.Mapper;

/** 订单照片表 Mapper：基础 CRUD + 条件构造器查询。 */
@Mapper
public interface OrderPhotoMapper extends BaseMapper<OrderPhoto> {
}
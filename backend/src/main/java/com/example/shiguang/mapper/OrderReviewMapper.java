package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.OrderReview;
import org.apache.ibatis.annotations.Mapper;

/** 订单评价表 Mapper：基础 CRUD + 条件构造器查询。 */
@Mapper
public interface OrderReviewMapper extends BaseMapper<OrderReview> {
}
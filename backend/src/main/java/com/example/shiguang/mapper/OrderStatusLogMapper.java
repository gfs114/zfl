package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.OrderStatusLog;
import org.apache.ibatis.annotations.Mapper;

/** 订单状态日志表 Mapper：只增不查改。 */
@Mapper
public interface OrderStatusLogMapper extends BaseMapper<OrderStatusLog> {
}
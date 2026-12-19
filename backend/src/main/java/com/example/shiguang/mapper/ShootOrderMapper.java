package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.ShootOrder;
import org.apache.ibatis.annotations.Mapper;

/** 订单表 Mapper：配合 @Version 乐观锁防止状态并发篡改。 */
@Mapper
public interface ShootOrderMapper extends BaseMapper<ShootOrder> {
}
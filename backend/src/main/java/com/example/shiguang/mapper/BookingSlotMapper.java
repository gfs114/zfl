package com.example.shiguang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shiguang.entity.BookingSlot;
import org.apache.ibatis.annotations.Mapper;

/** 档期表 Mapper：配合 @Version 乐观锁与唯一索引实现防撞单。 */
@Mapper
public interface BookingSlotMapper extends BaseMapper<BookingSlot> {
}
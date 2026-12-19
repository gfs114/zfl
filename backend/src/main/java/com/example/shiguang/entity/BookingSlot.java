package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 摄影师固定时段档期表（防撞单核心）。
 * 唯一约束 uk_photographer_date_slot(photographer_id, shoot_date, time_slot) + @Version 乐观锁。
 * 不声明逻辑删除字段，走正常物理操作/状态流转，避免与唯一索引冲突。
 */
@Data
@TableName("booking_slots")
public class BookingSlot {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 photographer_profiles.id */
    private Long photographerId;

    /** 预约拍摄日期 */
    private LocalDate shootDate;

    /** 时段：MORNING 上午 / AFTERNOON 下午 */
    private String timeSlot;

    /** 状态：AVAILABLE 可约 / LOCKED 已被订单锁定 / BLOCKED 摄影师自留不可约 */
    private String slotStatus;

    /** 占用该档期的订单 id（释放时置 NULL） */
    private Long orderId;

    /** 乐观锁版本号 */
    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
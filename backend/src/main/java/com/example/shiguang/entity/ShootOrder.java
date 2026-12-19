package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 约拍订单主表（12 态状态机核心）。
 * 含交易快照（价格/含精修数/加修单价/返修上限）与 @Version 乐观锁，防止并发重复确认或状态篡改。
 */
@Data
@TableName("shoot_orders")
public class ShootOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务订单号（唯一），如 SG202612160001 */
    private String orderNo;

    /** 下单客户 sys_user.id */
    private Long clientId;

    /** 承接摄影师 photographer_profiles.id */
    private Long photographerId;

    /** 预约套餐 photo_packages.id */
    private Long packageId;

    /** 锁定档期 booking_slots.id */
    private Long slotId;

    /** 拍摄日期快照 */
    private LocalDate shootDate;

    /** 拍摄时段快照（MORNING / AFTERNOON） */
    private String timeSlot;

    /** 约定拍摄地点 */
    private String shootLocation;

    /** 客户约拍需求/风格参考备注 */
    private String clientNote;

    /** 套餐基础费用快照 */
    private BigDecimal baseAmount;

    /** 套餐含精修张数快照 */
    private Integer includedRetouchCount;

    /** 超额加修单价快照 */
    private BigDecimal extraPhotoPrice;

    /** 客户实选精修总张数 */
    private Integer selectedRetouchCount;

    /** 超套餐加修张数 max(0, selected - included) */
    private Integer extraRetouchCount;

    /** 超额加片费 */
    private BigDecimal extraFee;

    /** 订单总金额 base_amount + extra_fee */
    private BigDecimal totalAmount;

    /** 模拟资金态：UNPAID / ESCROWED / SETTLED / PARTIAL_REFUNDED / REFUNDED */
    private String payStatus;

    /** 订单状态（12 态） */
    private String orderStatus;

    /** 已发起返修次数 */
    private Integer revisionUsed;

    /** 允许返修上限快照 */
    private Integer maxRevisionTimes;

    /** 最近一次返修意见汇总 */
    private String revisionNote;

    /** 验收结单时间 */
    private LocalDateTime completedAt;

    /** 乐观锁版本号 */
    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
package com.example.shiguang.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 订单列表卡片。counterpart 按角色自动取对方昵称（客户看摄影师、摄影师看客户）。 */
@Data
public class OrderListVO {

    private Long id;

    private String orderNo;

    private String orderStatus;

    private String payStatus;

    private BigDecimal totalAmount;

    private LocalDate shootDate;

    private String timeSlot;

    private String shootLocation;

    private String packageTitle;

    /** 对方昵称（客户视角为摄影师，摄影师视角为客户） */
    private String counterpartNickname;

    private String coverUrl;

    /** 客户备注（前端工作台列表展示） */
    private String remark;

    private LocalDateTime createdAt;
}
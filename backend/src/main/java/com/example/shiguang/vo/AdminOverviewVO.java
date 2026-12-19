package com.example.shiguang.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 管理员运营数据看板。 */
@Data
public class AdminOverviewVO {

    private Long totalUsers;

    private Long totalPhotographers;

    private Long totalOrders;

    /** 托管中金额（ESCROWED） */
    private BigDecimal escrowAmount;

    /** 已结算金额（SETTLED） */
    private BigDecimal settledAmount;

    private Long pendingPhotographerAudits;

    private Long pendingPackageAudits;

    private Long openDisputes;

    /** 各订单状态分布（状态 -> 数量） */
    private Map<String, Long> orderStatusDistribution;

    /** 热门风格分布（[{styleTag, count}]） */
    private List<Map<String, Object>> hotStyleDistribution;
}
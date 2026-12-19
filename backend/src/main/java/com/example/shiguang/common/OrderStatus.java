package com.example.shiguang.common;

/**
 * 约拍订单 12 态状态机常量（对齐需求规格说明书 3.1 状态机）。
 * 集中定义避免在 Service/状态校验里散落字符串魔法值。
 */
public final class OrderStatus {

    private OrderStatus() {
    }

    /** 待支付（客户已下单占档、未模拟托管） */
    public static final String PENDING_PAY = "PENDING_PAY";
    /** 待接单（已托管，等待摄影师接单/拒单） */
    public static final String PENDING_ACCEPT = "PENDING_ACCEPT";
    /** 已接单（摄影师已确认，待线下拍摄） */
    public static final String ACCEPTED = "ACCEPTED";
    /** 拍摄完成（待摄影师上传底片） */
    public static final String SHOT_DONE = "SHOT_DONE";
    /** 选片中（已提交底片，待客户选片） */
    public static final String SELECTING = "SELECTING";
    /** 精修中（客户已锁选片，待摄影师交付精修） */
    public static final String RETOUCHING = "RETOUCHING";
    /** 待验收（精修已提审，待客户验收/返修） */
    public static final String PENDING_ACCEPTANCE = "PENDING_ACCEPTANCE";
    /** 返修中（客户已打回，待摄影师重传精修） */
    public static final String REVISION_REQUESTED = "REVISION_REQUESTED";
    /** 纠纷中（履约冻结，待管理员仲裁） */
    public static final String DISPUTED = "DISPUTED";
    /** 已完成（已验收结算，解锁原图下载） */
    public static final String COMPLETED = "COMPLETED";
    /** 已取消（已退款并释放档期） */
    public static final String CANCELLED = "CANCELLED";
    /** 仲裁退款（管理员裁决退款，流程终止） */
    public static final String ARBITRATED_REFUND = "ARBITRATED_REFUND";
}
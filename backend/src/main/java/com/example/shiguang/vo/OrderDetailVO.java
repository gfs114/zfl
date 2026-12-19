package com.example.shiguang.vo;

import com.example.shiguang.entity.OrderDispute;
import com.example.shiguang.entity.OrderStatusLog;
import com.example.shiguang.entity.ShootOrder;
import lombok.Data;

import java.util.List;

/** 订单详情：订单本体 + 关联展示名 + 状态时间线 + 照片列表 + 纠纷单。 */
@Data
public class OrderDetailVO {

    /** 订单本体（含全部状态机与金额字段） */
    private ShootOrder order;

    private String packageTitle;

    private String clientNickname;

    private String photographerNickname;

    /** 订单关联的档期 id 对应日期时段已由 order 快照保存，这里补充套餐封面便于展示 */
    private String packageCoverUrl;

    /** 状态流转时间线 */
    private List<OrderStatusLog> timeline;

    /** 已上传底片与精修照片（仅公开字段） */
    private List<PhotoVO> photos;

    /** 纠纷单（无则为 null） */
    private OrderDispute dispute;
}
package com.example.shiguang.service;

import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ArbitrateDTO;
import com.example.shiguang.dto.DisputeCreateDTO;
import com.example.shiguang.entity.OrderDispute;
import com.example.shiguang.vo.FeDisputeDetailVO;
import com.example.shiguang.vo.FeDisputeListVO;
import com.example.shiguang.vo.OrderDetailVO;

import java.util.List;

/** 纠纷申诉与管理员仲裁服务。 */
public interface DisputeService {

    /** 履约异常阶段提交申诉，订单进入 DISPUTED 并写流转日志 */
    OrderDetailVO createDispute(Long orderId, DisputeCreateDTO dto);

    /** 管理员纠纷仲裁队列分页查询 */
    PageResult<OrderDispute> pageAdmin(String disputeStatus, long pageNum, long pageSize);

    /** T8 事务：管理员仲裁（落裁决 + 退款/结单 + 视阶段释档 + 扣信用分） */
    OrderDetailVO arbitrate(Long disputeId, ArbitrateDTO dto);

    /** 前端契约：纠纷列表（含订单号与双方昵称，disputeStatus 映射 OPEN→PENDING） */
    List<FeDisputeListVO> listFe();

    /** 前端契约：纠纷详情（举证 + 订单时间线 + 仲裁要素） */
    FeDisputeDetailVO getDisputeDetail(Long disputeId);
}
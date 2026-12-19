package com.example.shiguang.service;

import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.OrderCreateDTO;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.OrderListVO;

/** 订单预约、流转与模拟托管服务。 */
public interface OrderService {

    /** T1 事务：乐观锁占档 + 生成订单快照 + 写建单日志 */
    OrderDetailVO createOrder(OrderCreateDTO dto);

    /** 模拟托管支付：PENDING_PAY → PENDING_ACCEPT + ESCROWED */
    OrderDetailVO pay(Long id);

    /** T2 事务：客户取消订单、退款并释放档期 */
    OrderDetailVO cancel(Long id, String reason);

    /** 摄影师接单：PENDING_ACCEPT → ACCEPTED */
    OrderDetailVO accept(Long id);

    /** T2 事务：摄影师拒单、退款并释放档期 */
    OrderDetailVO reject(Long id, String reason);

    /** 摄影师标记拍摄完成：ACCEPTED → SHOT_DONE */
    OrderDetailVO shotDone(Long id, String remark);

    /** 按角色隔离分页查询订单列表 */
    PageResult<OrderListVO> pageMy(String orderStatus, String keyword, long pageNum, long pageSize);

    /** 订单详情（归属/管理员校验，含时间线、照片、纠纷单） */
    OrderDetailVO getDetail(Long id);
}
package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.OrderCreateDTO;
import com.example.shiguang.dto.ReasonDTO;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.OrderListVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 订单预约、流转与模拟托管。 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** 客户下单（T1：乐观锁占档 + 快照 + 日志） */
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> create(@Valid @RequestBody OrderCreateDTO dto) {
        return JsonResult.success("下单成功，请完成托管支付", orderService.createOrder(dto));
    }

    /** 客户模拟托管支付 */
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> pay(@PathVariable Long id) {
        return JsonResult.success("支付成功，等待摄影师接单", orderService.pay(id));
    }

    /** 客户取消订单（T2：退款 + 释档） */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> cancel(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        return JsonResult.success("订单已取消", orderService.cancel(id, dto.getReason()));
    }

    /** 摄影师接单 */
    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> accept(@PathVariable Long id) {
        return JsonResult.success("已接单", orderService.accept(id));
    }

    /** 摄影师拒单（T2：退款 + 释档） */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> reject(@PathVariable Long id, @Valid @RequestBody ReasonDTO dto) {
        return JsonResult.success("已拒单并释放档期", orderService.reject(id, dto.getReason()));
    }

    /** 摄影师标记拍摄完成 */
    @PostMapping("/{id}/shot-done")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> shotDone(@PathVariable Long id,
                                              @RequestBody(required = false) Map<String, String> body) {
        String remark = body == null ? null : body.get("remark");
        return JsonResult.success("已标记拍摄完成", orderService.shotDone(id, remark));
    }

    /** 订单列表（按角色隔离） */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public JsonResult<PageResult<OrderListVO>> page(
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return JsonResult.success("查询成功", orderService.pageMy(orderStatus, keyword, pageNum, pageSize));
    }

    /** 订单详情（时间线 + 照片 + 纠纷单） */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<OrderDetailVO> detail(@PathVariable Long id) {
        return JsonResult.success("查询成功", orderService.getDetail(id));
    }
}
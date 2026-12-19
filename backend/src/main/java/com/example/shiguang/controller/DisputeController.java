package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.dto.DisputeCreateDTO;
import com.example.shiguang.service.DisputeService;
import com.example.shiguang.vo.OrderDetailVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 纠纷申诉入口。管理端的纠纷列表/详情/仲裁端点
 * 已统一收敛到 AdminController（前端契约），此处仅保留旧契约的申诉入口。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;

    /** 客户/摄影师发起纠纷申诉（旧契约路径，前端走 /api/client/orders/{id}/disputes） */
    @PostMapping("/orders/{id}/disputes")
    @PreAuthorize("hasAnyRole('USER','PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> create(@PathVariable Long id, @Valid @RequestBody DisputeCreateDTO dto) {
        return JsonResult.success("申诉已提交，等待平台仲裁", disputeService.createDispute(id, dto));
    }
}
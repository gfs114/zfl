package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ReasonDTO;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.service.PhotoDeliveryService;
import com.example.shiguang.vo.FeOrderListVO;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.OrderListVO;
import com.example.shiguang.vo.PhotoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 前端契约摄影师履约台接口（/api/studio/orders/**）：
 * 接单/拒单/完工复用 OrderService，传片把前端多文件 + phase 参数
 * 适配为后端单文件上传 + 自动提交两步，业务事务全部复用原实现。
 */
@RestController
@RequestMapping("/api/studio/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PHOTOGRAPHER')")
public class StudioOrderController {

    private final OrderService orderService;
    private final PhotoDeliveryService photoDeliveryService;

    /** 履约订单列表：前端直接按数组渲染，按状态可选过滤 */
    @GetMapping
    public JsonResult<List<FeOrderListVO>> orders(@RequestParam(required = false) String status) {
        PageResult<OrderListVO> result = orderService.pageMy(status, null, 1, 1000);
        List<FeOrderListVO> list = result.getList().stream()
                .map(vo -> new FeOrderListVO(vo.getId(), vo.getOrderNo(), vo.getPackageTitle(),
                        vo.getCounterpartNickname(), vo.getCounterpartNickname(),
                        vo.getShootDate() == null ? "" : vo.getShootDate().toString(),
                        vo.getTimeSlot(), vo.getTotalAmount(), vo.getOrderStatus(), vo.getRemark()))
                .toList();
        return JsonResult.success("查询成功", list);
    }

    /** 接单 */
    @PostMapping("/{id}/accept")
    public JsonResult<Void> accept(@PathVariable Long id) {
        orderService.accept(id);
        return JsonResult.success("已接单");
    }

    /** 拒单（前端不带理由，后端补默认文案，事务内退款释档） */
    @PostMapping("/{id}/reject")
    public JsonResult<Void> reject(@PathVariable Long id) {
        orderService.reject(id, "摄影师拒单");
        return JsonResult.success("已拒单，档期已释放");
    }

    /** 标记拍摄完成 */
    @PostMapping("/{id}/shot-done")
    public JsonResult<Void> shotDone(@PathVariable Long id) {
        orderService.shotDone(id, null);
        return JsonResult.success("已标记拍摄完成");
    }

    /**
     * 传片（前端契约：多文件 files + phase=RAW|FINAL）。
     * RAW：逐张上传底片后自动提交选片；FINAL：精修片逐张关联客户已选底片，
     * 上传完成后自动提交验收，前端一次调用完成两步流转。
     */
    @PostMapping("/{id}/photos")
    public JsonResult<Void> uploadPhotos(@PathVariable Long id,
                                         @RequestParam("files") List<MultipartFile> files,
                                         @RequestParam("phase") String phase) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException("请选择要上传的照片");
        }
        if ("RAW".equals(phase)) {
            for (MultipartFile file : files) {
                photoDeliveryService.uploadRaw(id, file);
            }
            photoDeliveryService.submitRaw(id);
        } else if ("FINAL".equals(phase)) {
            // 精修片必须挂在客户已选中的底片下，多个文件轮询复用已选底片
            List<Long> parentIds = selectedRawIds(id);
            if (parentIds.isEmpty()) {
                throw new BusinessException("客户尚未选片，无法上传精修成片");
            }
            int index = 0;
            for (MultipartFile file : files) {
                photoDeliveryService.uploadRetouched(id, parentIds.get(index % parentIds.size()), file);
                index++;
            }
            photoDeliveryService.submitRetouched(id);
        } else {
            throw new BusinessException("照片阶段不合法");
        }
        return JsonResult.success("上传成功");
    }

    /** 客户已选中的底片 id 列表 */
    private List<Long> selectedRawIds(Long orderId) {
        OrderDetailVO detail = orderService.getDetail(orderId);
        if (detail.getPhotos() == null) {
            return List.of();
        }
        return detail.getPhotos().stream()
                .filter(p -> "RAW".equals(p.getPhotoType()) && p.getIsSelected() != null && p.getIsSelected() == 1)
                .map(PhotoVO::getId)
                .toList();
    }
}
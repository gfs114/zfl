package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.dto.PhotoSelectDTO;
import com.example.shiguang.dto.RevisionDTO;
import com.example.shiguang.service.PhotoDeliveryService;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.PhotoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 防白嫖照片交付：上传、选片加片、精修、返修、验收与鉴权原图下载。 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class PhotoDeliveryController {

    private final PhotoDeliveryService photoDeliveryService;

    /** 摄影师上传底片（T3：私有原图 + 水印预览） */
    @PostMapping("/{id}/photos/raw")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<PhotoVO> uploadRaw(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return JsonResult.success("底片上传成功", photoDeliveryService.uploadRaw(id, file));
    }

    /** 摄影师提交底片供选片 */
    @PostMapping("/{id}/photos/raw/submit")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> submitRaw(@PathVariable Long id) {
        return JsonResult.success("已提交，等待客户选片", photoDeliveryService.submitRaw(id));
    }

    /** 客户在线选片（T4：超含精修自动核算加片费） */
    @PostMapping("/{id}/photos/select")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> select(@PathVariable Long id, @Valid @RequestBody PhotoSelectDTO dto) {
        return JsonResult.success("选片已提交，进入精修阶段", photoDeliveryService.selectPhotos(id, dto));
    }

    /** 摄影师上传精修成片（T3：自动递增返修轮次） */
    @PostMapping("/{id}/photos/retouched")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<PhotoVO> uploadRetouched(@PathVariable Long id,
                                               @RequestParam("parentRawId") Long parentRawId,
                                               @RequestParam("file") MultipartFile file) {
        return JsonResult.success("精修成片上传成功", photoDeliveryService.uploadRetouched(id, parentRawId, file));
    }

    /** 摄影师提交精修验收 */
    @PostMapping("/{id}/photos/retouched/submit")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<OrderDetailVO> submitRetouched(@PathVariable Long id) {
        return JsonResult.success("已提交，等待客户验收", photoDeliveryService.submitRetouched(id));
    }

    /** 客户发起返修（T5：限次） */
    @PostMapping("/{id}/revision")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> revision(@PathVariable Long id, @Valid @RequestBody RevisionDTO dto) {
        return JsonResult.success("返修申请已提交", photoDeliveryService.requestRevision(id, dto));
    }

    /** 客户确认验收（T6：结算 + 成交数+1 + 解锁原图下载） */
    @PostMapping("/{id}/accept-delivery")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<OrderDetailVO> acceptDelivery(@PathVariable Long id) {
        return JsonResult.success("验收完成，已解锁高清原图下载", photoDeliveryService.acceptDelivery(id));
    }

    /**
     * 流式下载无水印原图。前端走 window.open 无法携带 Token，路径已在 Security 放行，
     * 匿名请求由服务端强校验订单已完成（COMPLETED）。
     */
    @GetMapping("/{id}/photos/{photoId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable Long photoId) {
        return photoDeliveryService.download(id, photoId);
    }
}
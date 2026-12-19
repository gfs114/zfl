package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.PackageDTO;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.service.PackageService;
import com.example.shiguang.vo.FeStudioPackageVO;
import com.example.shiguang.vo.PackageCardVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 套餐公开浏览 + 摄影师套餐管理。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PackageController {

    private final PackageService packageService;

    /** 公开：多维筛选分页查询套餐 */
    @GetMapping("/packages")
    public JsonResult<PageResult<PackageCardVO>> page(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String styleTag,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return JsonResult.success("查询成功",
                packageService.pagePublic(city, styleTag, minPrice, maxPrice, keyword, sortBy, pageNum, pageSize));
    }

    /** 公开：套餐详情 */
    @GetMapping("/packages/{id}")
    public JsonResult<PackageCardVO> detail(@PathVariable Long id) {
        return JsonResult.success("查询成功", packageService.getPublicDetail(id));
    }

    /** 工作台：我的套餐列表（前端契约直接按数组渲染，含审核与上下架状态） */
    @GetMapping("/studio/packages")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<List<FeStudioPackageVO>> myPackages(
            @RequestParam(required = false) Integer auditStatus) {
        List<PhotoPackage> packages = packageService.pageMy(auditStatus, 1, 1000).getList();
        List<FeStudioPackageVO> list = packages.stream()
                .map(pkg -> new FeStudioPackageVO(pkg.getId(), pkg.getTitle(), pkg.getStyleTag(),
                        pkg.getPrice(), pkg.getDurationHours(), pkg.getRetouchCount(),
                        pkg.getExtraPhotoPrice(), pkg.getMaxRevisionTimes(),
                        pkg.getAuditStatus() != null && pkg.getAuditStatus() == 1 ? 1 : 0,
                        pkg.getAuditStatus(), pkg.getAuditRemark()))
                .toList();
        return JsonResult.success("查询成功", list);
    }

    /** 工作台：新建套餐 */
    @PostMapping("/studio/packages")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<PhotoPackage> create(@Valid @RequestBody PackageDTO dto) {
        return JsonResult.success("套餐已创建，等待平台审核", packageService.createMy(dto));
    }

    /** 工作台：修改本人套餐 */
    @PutMapping("/studio/packages/{id}")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<PhotoPackage> update(@PathVariable Long id, @Valid @RequestBody PackageDTO dto) {
        return JsonResult.success("套餐已更新，等待平台审核", packageService.updateMy(id, dto));
    }

    /** 工作台：下架 / 重新提交审核 */
    @PatchMapping("/studio/packages/{id}/status")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<Void> changeStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        packageService.changeStatus(id, body.get("action"));
        return JsonResult.success("操作成功");
    }

    /** 工作台（前端契约）：在售/下架一键切换 */
    @PostMapping("/studio/packages/{id}/toggle")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<Void> toggle(@PathVariable Long id) {
        packageService.toggleMy(id);
        return JsonResult.success("操作成功");
    }
}
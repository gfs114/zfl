package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ProfileDTO;
import com.example.shiguang.service.PhotographerService;
import com.example.shiguang.vo.PhotographerCardVO;
import com.example.shiguang.vo.PhotographerDetailVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 摄影师公开发现 + 摄影师档案工作台。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PhotographerController {

    private final PhotographerService photographerService;

    /** 公开：分页查询审核通过的摄影师（前端分页参数名为 page） */
    @GetMapping("/photographers")
    public JsonResult<PageResult<PhotographerCardVO>> page(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String styleTag,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(name = "page", required = false) Long page,
            @RequestParam(name = "pageNum", required = false) Long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        // 兼容前端 page 与旧契约 pageNum 两种页码参数
        long current = pageNum != null ? pageNum : (page != null ? page : 1L);
        return JsonResult.success("查询成功",
                photographerService.pagePublic(city, styleTag, keyword, sortBy, current, pageSize));
    }

    /** 公开：摄影师主页详情 */
    @GetMapping("/photographers/{id}")
    public JsonResult<PhotographerDetailVO> detail(@PathVariable Long id) {
        return JsonResult.success("查询成功", photographerService.getPublicDetail(id));
    }

    /** 工作台：查看我的档案 */
    @GetMapping("/studio/profile")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<PhotographerDetailVO> myProfile() {
        return JsonResult.success("查询成功", photographerService.getMyProfile());
    }

    /** 工作台：提交/更新认证档案（前端用 POST，同时兼容 PUT） */
    @PostMapping("/studio/profile")
    @PutMapping("/studio/profile")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<Void> saveProfile(@Valid @RequestBody ProfileDTO dto) {
        photographerService.saveProfile(dto);
        return JsonResult.success("档案已提交，等待平台审核");
    }
}
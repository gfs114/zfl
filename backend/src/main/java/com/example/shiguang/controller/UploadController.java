package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.service.FileService;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.vo.FileUploadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 前端契约上传入口：el-upload 直传 /api/uploads（不带分类参数），
 * 统一按作品集分类落公开目录，返回 { fileId, url } 供表单回显。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UploadController {

    private final FileService fileService;
    private final OrderSupport support;

    @PostMapping("/uploads")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<FileUploadVO> upload(@RequestParam("file") MultipartFile file) {
        SysUser user = support.currentUser();
        return JsonResult.success("上传成功", fileService.uploadPublic(file, "PORTFOLIO", user.getId()));
    }
}
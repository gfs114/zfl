package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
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

import java.util.Set;

/** 通用公开图片上传（头像 / 作品集 / 举证图）。 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> PUBLIC_CATEGORY = Set.of("AVATAR", "PORTFOLIO", "EVIDENCE");

    private final FileService fileService;
    private final OrderSupport support;

    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<FileUploadVO> upload(@RequestParam("file") MultipartFile file,
                                           @RequestParam("category") String category) {
        if (!PUBLIC_CATEGORY.contains(category)) {
            throw new BusinessException("不支持的文件分类");
        }
        SysUser user = support.currentUser();
        return JsonResult.success("上传成功", fileService.uploadPublic(file, category, user.getId()));
    }

}
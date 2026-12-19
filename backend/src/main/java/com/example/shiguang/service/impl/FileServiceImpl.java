package com.example.shiguang.service.impl;

import com.example.shiguang.entity.FileInfo;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.mapper.FileInfoMapper;
import com.example.shiguang.service.FileService;
import com.example.shiguang.vo.FileUploadVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 文件服务实现：上传六步（判空 → 取扩展名 → UUID+时间戳唯一名 → 日期目录 → 落盘 → 入库）。
 * 公开图与私有原图通过不同根目录隔离；私有原图 relative_url 置空，防止路径外泄。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private static final Set<String> ALLOW_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_SIZE = 15L * 1024 * 1024;
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd");

    private final FileInfoMapper fileInfoMapper;

    @Value("${app.storage.uploads-path}")
    private String uploadsPath;

    @Value("${app.storage.protected-path}")
    private String protectedPath;

    @Override
    public FileUploadVO uploadPublic(MultipartFile file, String category, Long uploaderId) {
        FileInfo info = doSave(file, category, uploadsPath, uploaderId, true);
        return new FileUploadVO(info.getId(), info.getRelativeUrl());
    }

    @Override
    public FileInfo saveOriginal(MultipartFile file, String category, Long uploaderId) {
        return doSave(file, category, protectedPath, uploaderId, false);
    }

    /** 公共保存逻辑：公开图返回可访问 URL，私有原图 relative_url 置空 */
    private FileInfo doSave(MultipartFile file, String category, String baseDir, Long uploaderId, boolean publicAccess) {
        validate(file);
        String originalName = file.getOriginalFilename() == null ? "unknown" : file.getOriginalFilename();
        String ext = getExtension(originalName);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "_" + System.currentTimeMillis() + "." + ext;

        LocalDate now = LocalDate.now();
        String datePath = now.format(YEAR) + "/" + now.format(MONTH) + "/" + now.format(DAY);
        // 必须先转绝对路径：Servlet 容器对相对路径的 transferTo 会解析到临时目录导致落盘异常
        Path dir = Paths.get(baseDir, category.toLowerCase(), now.format(YEAR), now.format(MONTH), now.format(DAY))
                .toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName);
            // 用流复制替代 transferTo，规避容器临时文件移动语义带来的挂起与跨盘问题
            try (var input = file.getInputStream()) {
                Files.copy(input, target);
            }

            FileInfo info = new FileInfo();
            info.setOriginalName(originalName);
            info.setStoredName(storedName);
            info.setFileCategory(category);
            info.setFilePath(target.toAbsolutePath().normalize().toString());
            info.setFileSize(file.getSize());
            info.setContentType(file.getContentType() == null ? "image/jpeg" : file.getContentType());
            info.setUploaderId(uploaderId);
            if (publicAccess) {
                info.setRelativeUrl("/uploads/" + category.toLowerCase() + "/" + datePath + "/" + storedName);
            } else {
                // 私有原图不暴露任何可拼接的访问路径
                info.setRelativeUrl(null);
            }
            fileInfoMapper.insert(info);
            return info;
        } catch (IOException e) {
            log.error("文件保存失败: {}", e.getMessage(), e);
            throw new BusinessException("文件保存失败，请重试");
        }
    }

    /** 上传校验：非空、大小上限、扩展名与 MIME 白名单 */
    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("单张图片大小不能超过 15MB");
        }
        String ext = getExtension(file.getOriginalFilename());
        if (!ALLOW_EXT.contains(ext)) {
            throw new BusinessException("仅支持 jpg / jpeg / png / webp 格式图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException("文件类型不符，仅支持图片上传");
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
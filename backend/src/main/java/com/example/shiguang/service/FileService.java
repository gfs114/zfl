package com.example.shiguang.service;

import com.example.shiguang.entity.FileInfo;
import com.example.shiguang.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务（对齐第 12 讲）：通用公开上传 + 私有原图保存。
 */
public interface FileService {

    /**
     * 通用公开图片上传（头像 / 作品集 / 举证图），存公开目录并映射 /uploads 访问。
     *
     * @param file       上传文件
     * @param category   分类（AVATAR / PORTFOLIO / EVIDENCE）
     * @param uploaderId 上传者 id
     * @return 文件 id 与公开访问 URL
     */
    FileUploadVO uploadPublic(MultipartFile file, String category, Long uploaderId);

    /**
     * 保存高清无水印原图到私有目录（不静态暴露，仅鉴权下载）。
     *
     * @param file       上传文件
     * @param category   分类（RAW_ORIGINAL / RETOUCH_ORIGINAL）
     * @param uploaderId 上传者 id
     * @return 已入库的 FileInfo（relative_url 为 null）
     */
    FileInfo saveOriginal(MultipartFile file, String category, Long uploaderId);
}
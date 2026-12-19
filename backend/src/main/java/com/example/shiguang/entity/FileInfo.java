package com.example.shiguang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 本地文件元数据表（对齐第 12 讲）。
 * 通过 fileCategory 区分公开预览目录与私有原图保护目录；私有原图 relative_url 置空，严禁外泄路径。
 */
@Data
@TableName("file_info")
public class FileInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String originalName;

    /** UUID+时间戳存储名 */
    private String storedName;

    /** 分类：AVATAR / PORTFOLIO / EVIDENCE / RAW_ORIGINAL / RAW_WATERMARK / RETOUCH_ORIGINAL / RETOUCH_WATERMARK */
    private String fileCategory;

    /** 公开资源访问路径（私有原图为 NULL） */
    private String relativeUrl;

    /** 服务端本地磁盘存储路径 */
    private String filePath;

    private Long fileSize;

    private String contentType;

    /** 上传者 sys_user.id */
    private Long uploaderId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime uploadTime;
}
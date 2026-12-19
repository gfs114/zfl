package com.example.shiguang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 通用公开图片上传结果。 */
@Data
@AllArgsConstructor
public class FileUploadVO {

    private Long fileId;

    private String url;
}
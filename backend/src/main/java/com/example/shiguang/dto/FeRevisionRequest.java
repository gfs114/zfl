package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 前端契约返修请求：opinion 为返修意见，photoIds 可选指定照片
 */
public record FeRevisionRequest(

        List<Long> photoIds,

        @NotBlank(message = "请填写返修意见")
        @Size(max = 300, message = "返修意见长度不能超过300")
        String opinion
) {
}
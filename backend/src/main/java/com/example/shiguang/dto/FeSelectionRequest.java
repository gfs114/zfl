package com.example.shiguang.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

/**
 * 前端契约选片请求：photoIds 勾选精修底片，remarks 为单张修图要求
 */
public record FeSelectionRequest(

        @NotEmpty(message = "请至少勾选一张底片")
        List<Long> photoIds,

        /** photoId → 修图要求 */
        Map<Long, String> remarks
) {
}
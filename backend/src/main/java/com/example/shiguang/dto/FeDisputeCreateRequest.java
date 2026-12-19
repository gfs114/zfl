package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 前端契约申诉请求：disputeType 为中文标签（如「爽约」），
 * 由适配层映射为后端 DisputeCreateDTO.reasonType
 */
public record FeDisputeCreateRequest(

        @NotBlank(message = "请选择问题类型")
        @Size(max = 50, message = "问题类型不能超过50")
        String disputeType,

        @NotBlank(message = "请描述遇到的问题")
        @Size(max = 1000, message = "问题描述不能超过1000")
        String description,

        List<String> evidenceUrls
) {
}
package com.example.shiguang.vo;

/**
 * 前端契约时间线节点：createdAt 已格式化为 yyyy-MM-dd HH:mm:ss
 */
public record FeStatusLogVO(
        String toStatus,
        String remark,
        String createdAt
) {
}
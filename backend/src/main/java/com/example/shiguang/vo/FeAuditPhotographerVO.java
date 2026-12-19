package com.example.shiguang.vo;

import java.util.List;

/**
 * 前端契约待审核摄影师卡片：nickname 来自关联用户，portfolioUrls 已解析为数组
 */
public record FeAuditPhotographerVO(
        Long id,
        String nickname,
        String city,
        String styleTags,
        String bio,
        String equipmentDesc,
        List<String> portfolioUrls
) {
}
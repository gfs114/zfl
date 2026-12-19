package com.example.shiguang.common;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

/**
 * 轻量 JSON 数组与 List&lt;String&gt; 互转工具（Spring Boot 4 使用 Jackson 3 的 tools.jackson 包名）。
 * 用于 portfolio_urls / evidence_urls 等 JSON 数组字段，避免引入 MyBatis-Plus TypeHandler 的版本兼容问题。
 */
public final class Jsons {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    private Jsons() {
    }

    /** List&lt;String&gt; → JSON 数组字符串；空则存 null */
    public static String toJson(List<String> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return MAPPER.writeValueAsString(list);
    }

    /** JSON 数组字符串 → List&lt;String&gt;；空/解析失败返回空列表 */
    public static List<String> toStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, STRING_LIST);
        } catch (Exception e) {
            return List.of();
        }
    }
}
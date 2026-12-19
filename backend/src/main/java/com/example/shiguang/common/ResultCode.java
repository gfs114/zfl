package com.example.shiguang.common;

/**
 * 统一业务状态码枚举（对齐第 03 讲讲义写法：final 字段 + 只读 getter，避免魔法值散落）。
 * HTTP 状态码与 code 保持一致，支撑契约文档的双层错误契约。
 */
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "找不到资源"),
    CONFLICT(409, "资源状态冲突"),
    FAILED(5001, "操作失败"),
    INTERNAL_SERVER_ERROR(500, "服务器内部错误");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

}
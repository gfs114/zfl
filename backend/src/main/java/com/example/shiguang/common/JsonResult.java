package com.example.shiguang.common;

import lombok.Data;

/**
 * 统一 JSON 响应封装（对齐第 03 讲讲义写法：私有构造 + 静态工厂，保证创建入口唯一）。
 */
@Data
public class JsonResult<T> {

    private Integer code;
    private String message;
    private T data;

    private JsonResult(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> JsonResult<T> success(String message) {
        return new JsonResult<>(ResultCode.SUCCESS.getCode(), message, null);
    }

    public static <T> JsonResult<T> success(String message, T data) {
        return new JsonResult<>(ResultCode.SUCCESS.getCode(), message, data);
    }

    public static <T> JsonResult<T> success(int code, String message, T data) {
        return new JsonResult<>(code, message, data);
    }

    public static <T> JsonResult<T> failed(String message) {
        return new JsonResult<>(ResultCode.FAILED.getCode(), message, null);
    }

    public static <T> JsonResult<T> failed(ResultCode resultCode) {
        return new JsonResult<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    public static <T> JsonResult<T> failed(int code, String message) {
        return new JsonResult<>(code, message, null);
    }

    public static <T> JsonResult<T> failed(int code, String message, T data) {
        return new JsonResult<>(code, message, data);
    }
}
package com.example.shiguang.exception;

/**
 * 自定义业务异常（对齐第 04 讲讲义写法：继承 RuntimeException）。
 * 额外携带业务状态码 code，HTTP 状态码与 code 保持一致（默认 400）。
 */
public class BusinessException extends RuntimeException {

    private final Integer code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
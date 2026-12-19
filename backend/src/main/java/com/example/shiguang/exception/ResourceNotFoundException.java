package com.example.shiguang.exception;

/**
 * 资源不存在异常（对齐第 04 讲讲义写法：继承 RuntimeException），统一返回 404。
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
package com.example.shiguang.exception;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * 全局异常处理器（@RestControllerAdvice），将各层抛出的异常统一翻译为规范 JsonResult。
 * 设计要点：
 * 1. HTTP 状态码与 JsonResult.code 严格一致，满足契约文档的双层错误契约；
 * 2. Spring Security 的认证/授权异常（401/403）显式重抛，交由 Security 的
 *    JwtAuthenticationEntryPoint / AccessDeniedHandlerImpl 处理，避免被此处拦截吞掉语义。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 资源不存在 → 404 */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<JsonResult<Void>> handleResourceNotFound(ResourceNotFoundException e) {
        log.warn("资源不存在: {}", e.getMessage());
        return build(ResultCode.NOT_FOUND.getCode(), e.getMessage());
    }

    /** 业务规则不合法 → 使用异常自带的 code（400/401/403/409 等），HTTP 与 code 一致 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<JsonResult<Void>> handleBusiness(BusinessException e) {
        log.warn("业务异常 [{}]: {}", e.getCode(), e.getMessage());
        return build(e.getCode(), e.getMessage());
    }

    /** @Valid 参数校验失败 → 400，收集「字段 → 错误信息」明细 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<JsonResult<Map<String, String>>> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        log.warn("参数校验失败: {}", errors);
        JsonResult<Map<String, String>> body = JsonResult.failed(ResultCode.BAD_REQUEST.getCode(), "参数校验失败", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * Security 授权/认证异常显式重抛：已登录但越权（@PreAuthorize 拒绝、访问他人资源）抛出
     * AccessDeniedException/AuthorizationDeniedException，未认证访问受保护资源抛出
     * AuthenticationException。统一交还给 Security 过滤链的 401/403 处理器，保持语义清晰。
     */
    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class, AuthenticationException.class})
    public void handleSecurityException(Exception e) throws Exception {
        throw e;
    }

    /** 请求路径不存在 → 404（避免落入兜底被误报为 500） */
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<JsonResult<Void>> handleNoResourceFound(
            org.springframework.web.servlet.resource.NoResourceFoundException e) {
        return build(ResultCode.NOT_FOUND.getCode(), "接口不存在");
    }

    /** 兜底：未预期的服务器异常 → 500 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<JsonResult<Void>> handleException(Exception e) {
        log.error("服务器内部错误: ", e);
        return build(ResultCode.INTERNAL_SERVER_ERROR.getCode(), "服务器内部错误，请稍后再试");
    }

    private ResponseEntity<JsonResult<Void>> build(int code, String message) {
        JsonResult<Void> body = JsonResult.failed(code, message);
        HttpStatus status = HttpStatus.resolve(code);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return ResponseEntity.status(status).body(body);
    }
}
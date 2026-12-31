package com.soundemotion.common.exception;

import com.soundemotion.common.result.ApiEnvelopes.ErrorBody;
import com.soundemotion.filter.ApiRequestGuardFilter;
import com.soundemotion.common.result.ApiEnvelopes.ErrorEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.FieldErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import com.soundemotion.filter.RequestIdFilter;

/**
 * 全局异常处理器（@RestControllerAdvice）：把 Controller 层抛出的各种 Java 异常
 * 统一翻译成接口文档约定的 { "error": { "code", "message", "details" }, "requestId" } JSON 格式。
 *
 * <p>这样 Controller 和 Service 无需到处写 try-catch 拼错误响应，前端收到的错误格式永远一致。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理业务主动抛出的 ApiException（最常见：401、403、404、409 等业务语义错误）。
     * 若携带 retryAfterSeconds，同步写入 Retry-After 响应头。
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorEnvelope> handleApiException(ApiException ex, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (ex.getRetryAfterSeconds() != null) {
            headers.set("Retry-After", Long.toString(Math.max(1, ex.getRetryAfterSeconds())));
        }
        ErrorEnvelope envelope = new ErrorEnvelope(new ErrorBody(ex.getCode(), ex.getMessage(), ex.getDetails()), requestId(request));
        return ResponseEntity.status(ex.getStatus()).headers(headers).body(envelope);
    }

    /**
     * 处理 @RequestBody @Valid 触发的 Bean Validation 校验失败：把同一字段的多个报错合并为第一条提示，保持简洁。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorEnvelope> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> byField = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            byField.putIfAbsent(error.getField(), error.getDefaultMessage() == null ? "参数格式不正确" : error.getDefaultMessage());
        }
        List<FieldErrorDetail> details = new ArrayList<>();
        byField.forEach((field, message) -> details.add(new FieldErrorDetail(field, message)));
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "提交内容未通过校验", details), request);
    }

    /** 处理方法参数/路径变量上的 Bean Validation 约束违反异常。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorEnvelope> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> new FieldErrorDetail(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "提交内容未通过校验", details), request);
    }

    /** 处理请求体为空、JSON 语法错误，或因超过请求体大小限制被截断的情况（后者返回 413）。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorEnvelope> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        if (ApiRequestGuardFilter.isLimitCause(ex)) {
            return error(HttpStatus.PAYLOAD_TOO_LARGE, ErrorBody.of("PAYLOAD_TOO_LARGE", "请求体过大"), request);
        }
        return error(HttpStatus.BAD_REQUEST, ErrorBody.of("VALIDATION_ERROR", "请求体为空或 JSON 格式不正确"), request);
    }

    /** 处理 @RequestParam 类型转换失败（例如把非数字字符串传给 int limit）。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorEnvelope> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "请求参数类型不正确",
                List.of(new FieldErrorDetail(ex.getName(), "参数值不合法"))), request);
    }

    /** 处理必填 @RequestParam 缺失（HTTP 400）。 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorEnvelope> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "缺少必要查询参数",
                List.of(new FieldErrorDetail(ex.getParameterName(), "参数不能为空"))), request);
    }

    /** 处理 Content-Type 非 application/json（HTTP 415）。 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorEnvelope> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorBody.of("UNSUPPORTED_MEDIA_TYPE", "仅支持 application/json 请求"), request);
    }

    /** 处理 HTTP 请求方法不匹配（例如对只读接口发了 DELETE，返回 405）。 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorEnvelope> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, ErrorBody.of("METHOD_NOT_ALLOWED", "请求方法不受支持"), request);
    }

    /** 处理静态资源或路由未找到（HTTP 404）。 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorEnvelope> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ErrorBody.of("NOT_FOUND", "请求的资源不存在"), request);
    }

    /**
     * 兜底处理数据库完整性约束异常（如并发插入触发唯一索引冲突时未被 Service 单独捕获的情况，返回 409）。
     * MyBatis-Spring 会自动将 JDBC SQLException 翻译为该 Spring 统一异常。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorEnvelope> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity conflict requestId={}", requestId(request));
        return error(HttpStatus.CONFLICT, ErrorBody.of("RESOURCE_CONFLICT", "资源状态冲突，请刷新后重试"), request);
    }

    /**
     * 兜底处理一切未预料的异常：服务端记录完整堆栈日志（带 requestId 便于定位），
     * 对外只返回通用 500 INTERNAL_ERROR，绝不向客户端泄露 SQL、类名或堆栈等内部细节。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorEnvelope> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error requestId={}", requestId(request), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorBody.of("INTERNAL_ERROR", "服务器暂时无法完成请求"), request);
    }

    /** 私有辅助方法：构造统一 application/json 的 ResponseEntity 错误响应。 */
    private ResponseEntity<ErrorEnvelope> error(HttpStatus status, ErrorBody body, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.status(status).headers(headers).body(new ErrorEnvelope(body, requestId(request)));
    }

    /** 获取当前请求对应的 requestId。 */
    private String requestId(HttpServletRequest request) {
        return RequestIdFilter.currentRequestId(request);
    }
}

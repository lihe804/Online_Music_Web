package com.soundemotion.common.exception;

import com.soundemotion.common.result.ApiEnvelopes.FieldErrorDetail;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * 业务异常基类：业务层（Service）通过抛出该异常表达“预期的业务失败”，
 * 再由 {@link GlobalExceptionHandler} 统一转换为规范的错误 JSON 与 HTTP 状态码。
 */
public class ApiException extends RuntimeException {

    /** 对应的 HTTP 状态码（如 400、401、403、404、409、429） */
    private final HttpStatus status;
    /** 机器可读的业务错误码（前端 switch 判断用） */
    private final String code;
    /** 字段级校验失败明细（可选） */
    private final List<FieldErrorDetail> details;
    /** 限流错误时建议重试等待秒数（可选，映射到 Retry-After 响应头） */
    private final Long retryAfterSeconds;

    /**
     * 最简构造器：仅状态码、错误码和提示信息。
     */
    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, null, null);
    }

    /**
     * 带字段错误明细的构造器。
     */
    public ApiException(HttpStatus status, String code, String message, List<FieldErrorDetail> details) {
        this(status, code, message, details, null);
    }

    /**
     * 完整参数构造器。
     *
     * @param status             HTTP 状态码
     * @param code               业务错误码
     * @param message            用户可读错误信息
     * @param details            字段错误明细（可空）
     * @param retryAfterSeconds  重试等待秒数（可空）
     */
    public ApiException(HttpStatus status, String code, String message, List<FieldErrorDetail> details, Long retryAfterSeconds) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** @return HTTP 状态码 */
    public HttpStatus getStatus() {
        return status;
    }

    /** @return 业务错误码 */
    public String getCode() {
        return code;
    }

    /** @return 字段错误明细列表 */
    public List<FieldErrorDetail> getDetails() {
        return details;
    }

    /** @return Retry-After 秒数 */
    public Long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    /**
     * 构造参数校验失败异常（HTTP 400，代码 VALIDATION_ERROR）。
     */
    public static ApiException validation(List<FieldErrorDetail> details) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "提交内容未通过校验", details);
    }

    /**
     * 构造单字段校验失败异常（HTTP 400）。
     *
     * @param field   字段名
     * @param message 错误原因
     */
    public static ApiException validation(String field, String message) {
        return validation(List.of(new FieldErrorDetail(field, message)));
    }

    /** 构造非法游标异常（HTTP 400 INVALID_CURSOR）。 */
    public static ApiException invalidCursor() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "分页游标无效或已损坏");
    }

    /** 构造作品不存在异常（HTTP 404 TRACK_NOT_FOUND）。 */
    public static ApiException trackNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "作品不存在或未发布");
    }

    /** 构造评论不存在异常（HTTP 404 COMMENT_NOT_FOUND）。 */
    public static ApiException commentNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "评论不存在");
    }
}

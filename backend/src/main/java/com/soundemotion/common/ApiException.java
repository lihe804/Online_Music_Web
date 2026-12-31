package com.soundemotion.common;

import com.soundemotion.common.ApiEnvelopes.FieldErrorDetail;
import java.util.List;
import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<FieldErrorDetail> details;
    private final Long retryAfterSeconds;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, null, null);
    }

    public ApiException(HttpStatus status, String code, String message, List<FieldErrorDetail> details) {
        this(status, code, message, details, null);
    }

    public ApiException(HttpStatus status, String code, String message, List<FieldErrorDetail> details, Long retryAfterSeconds) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public List<FieldErrorDetail> getDetails() {
        return details;
    }

    public Long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    public static ApiException validation(List<FieldErrorDetail> details) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "提交内容未通过校验", details);
    }

    public static ApiException validation(String field, String message) {
        return validation(List.of(new FieldErrorDetail(field, message)));
    }

    public static ApiException invalidCursor() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "分页游标无效或已损坏");
    }

    public static ApiException trackNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "TRACK_NOT_FOUND", "作品不存在或未发布");
    }

    public static ApiException commentNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "评论不存在");
    }
}

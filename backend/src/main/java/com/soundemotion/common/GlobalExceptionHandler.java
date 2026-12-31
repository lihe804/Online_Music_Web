package com.soundemotion.common;

import com.soundemotion.common.ApiEnvelopes.ErrorBody;
import com.soundemotion.security.ApiRequestGuardFilter;
import com.soundemotion.common.ApiEnvelopes.ErrorEnvelope;
import com.soundemotion.common.ApiEnvelopes.FieldErrorDetail;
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

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorEnvelope> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorDetail> details = ex.getConstraintViolations().stream()
                .map(v -> new FieldErrorDetail(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "提交内容未通过校验", details), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorEnvelope> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        if (ApiRequestGuardFilter.isLimitCause(ex)) {
            return error(HttpStatus.PAYLOAD_TOO_LARGE, ErrorBody.of("PAYLOAD_TOO_LARGE", "请求体过大"), request);
        }
        return error(HttpStatus.BAD_REQUEST, ErrorBody.of("VALIDATION_ERROR", "请求体为空或 JSON 格式不正确"), request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorEnvelope> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "请求参数类型不正确",
                List.of(new FieldErrorDetail(ex.getName(), "参数值不合法"))), request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorEnvelope> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, new ErrorBody("VALIDATION_ERROR", "缺少必要查询参数",
                List.of(new FieldErrorDetail(ex.getParameterName(), "参数不能为空"))), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorEnvelope> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorBody.of("UNSUPPORTED_MEDIA_TYPE", "仅支持 application/json 请求"), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorEnvelope> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, ErrorBody.of("METHOD_NOT_ALLOWED", "请求方法不受支持"), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorEnvelope> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, ErrorBody.of("NOT_FOUND", "请求的资源不存在"), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorEnvelope> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity conflict requestId={}", requestId(request));
        return error(HttpStatus.CONFLICT, ErrorBody.of("RESOURCE_CONFLICT", "资源状态冲突，请刷新后重试"), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorEnvelope> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error requestId={}", requestId(request), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorBody.of("INTERNAL_ERROR", "服务器暂时无法完成请求"), request);
    }

    private ResponseEntity<ErrorEnvelope> error(HttpStatus status, ErrorBody body, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.status(status).headers(headers).body(new ErrorEnvelope(body, requestId(request)));
    }

    private String requestId(HttpServletRequest request) {
        return RequestIdFilter.currentRequestId(request);
    }
}

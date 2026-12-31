package com.soundemotion.common.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.common.result.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.result.ApiEnvelopes.ErrorEnvelope;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import com.soundemotion.filter.RequestIdFilter;

/**
 * Servlet Filter 链专用 JSON 错误响应写出器。
 *
 * <p>为什么单独有这个类：@RestControllerAdvice 只能捕获进入 Spring MVC Controller 后抛出的异常，
 * 而 CSRF 拦截、限流、未登录拦截等都发生在 Servlet Filter 阶段（更早），此时必须通过本类手动向 response 写出 JSON。</p>
 */
@Component
public class ApiErrorWriter {

    private final ObjectMapper objectMapper;

    /**
     * 构造错误写出器。
     *
     * @param objectMapper Spring 管理的 JSON 序列化器（共享全局日期/格式配置）
     */
    public ApiErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 写出简单错误响应（不含字段明细和 Retry-After 头）。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param status   HTTP 状态码
     * @param code     业务错误码
     * @param message  错误提示
     * @throws IOException 响应流写入失败时抛出
     */
    public void write(HttpServletRequest request, HttpServletResponse response, int status, String code, String message)
            throws IOException {
        write(request, response, status, new ErrorBody(code, message, null), null);
    }

    /**
     * 写出完整错误响应：重置缓冲区、设置 UTF-8 JSON 编码、可选 Retry-After 头，并自动附上当前 requestId。
     *
     * @param request          当前请求
     * @param response         当前响应
     * @param status           HTTP 状态码
     * @param body             错误详情体
     * @param retryAfterSeconds 限流场景下建议客户端多少秒后重试（为 null 时不写 Retry-After 头）
     * @throws IOException 响应流写入失败时抛出
     */
    public void write(HttpServletRequest request, HttpServletResponse response, int status, ErrorBody body, Long retryAfterSeconds)
            throws IOException {
        if (response.isCommitted()) {
            // 响应流已经提交给客户端（例如流式传输了一半音频），无法再改写状态码和 JSON，直接返回
            return;
        }
        response.resetBuffer();
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        if (retryAfterSeconds != null) {
            response.setHeader("Retry-After", Long.toString(Math.max(1, retryAfterSeconds)));
        }
        objectMapper.writeValue(response.getOutputStream(), new ErrorEnvelope(body, RequestIdFilter.currentRequestId(request)));
    }
}

package com.soundemotion.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.soundemotion.common.exception.ApiErrorWriter;
import com.soundemotion.common.exception.GlobalExceptionHandler;

/**
 * 请求唯一标识过滤器：为每个进入后端的请求生成唯一 requestId（形如 req_xxxxxxxx）。
 *
 * <p>作用链路：
 * 1. 存入 request 属性，供 GlobalExceptionHandler / ApiErrorWriter 拼到错误响应 JSON 中；
 * 2. 写入响应头 X-Request-Id，前端报错排查时可一眼看到；
 * 3. 放入 SLF4J MDC，使本次请求期间打印的所有日志都带上同一个 requestId，方便在日志文件中串联上下文。
 * 优先级设为最高（HIGHEST_PRECEDENCE），确保后续所有 Filter 都在它的追踪范围内执行。</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    /** request 属性键名（用全限定类名防冲突） */
    public static final String REQUEST_ATTRIBUTE = RequestIdFilter.class.getName() + ".requestId";
    /** 日志 MDC 键名 */
    public static final String MDC_KEY = "requestId";

    /**
     * 核心过滤逻辑：生成 ID -> 写入 request/响应头/MDC -> 放行后续链 -> finally 中清理 MDC 防线程池串号。
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        request.setAttribute(REQUEST_ATTRIBUTE, requestId);
        response.setHeader("X-Request-Id", requestId);
        MDC.put(MDC_KEY, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // Tomcat 线程池会复用工作线程，请求结束必须移除 MDC，否则下一个复用线程的请求会误带旧 requestId
            MDC.remove(MDC_KEY);
        }
    }

    /**
     * 静态工具方法：从当前请求中安全获取 requestId（兼容 Filter 最外层之外的调用场景）。
     *
     * @param request 当前 HTTP 请求
     * @return 当前请求的 requestId；极端情况下未找到时返回 req_unknown
     */
    public static String currentRequestId(HttpServletRequest request) {
        Object attribute = request.getAttribute(REQUEST_ATTRIBUTE);
        if (attribute instanceof String value && !value.isBlank()) {
            return value;
        }
        String mdcValue = MDC.get(MDC_KEY);
        return mdcValue != null ? mdcValue : "req_unknown";
    }
}

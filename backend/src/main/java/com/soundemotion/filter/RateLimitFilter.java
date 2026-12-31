package com.soundemotion.filter;

import com.soundemotion.common.result.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.exception.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;
import com.soundemotion.config.SecurityProperties;
import com.soundemotion.security.AppUserPrincipal;
import com.soundemotion.service.RateLimitService;

/**
 * 接口限流过滤器：针对容易被滥用/刷接口的 POST 端点做速率限制。
 *
 * <ul>
 *   <li>登录与注册（/api/v1/auth/login、/register）：按客户端 IP 限流（防暴力破解密码与批量恶意注册）；</li>
 *   <li>发表评论（POST /api/v1/tracks/{id}/comments）：登录用户按用户 ID 限流，未登录按 IP 限流（防刷屏）。</li>
 * </ul>
 * 超限返回 HTTP 429（错误码 RATE_LIMITED）并附带 Retry-After 响应头告知还需等待多少秒。
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final SecurityProperties properties;
    private final ApiErrorWriter errorWriter;

    /**
     * 构造限流过滤器并注入限流计数服务、安全配置与统一错误响应写出器。
     *
     * @param rateLimitService 内存滑动窗口限流服务
     * @param properties       安全配置（限流阈值、窗口时长等）
     * @param errorWriter      统一错误响应 JSON 写出器
     */
    public RateLimitFilter(RateLimitService rateLimitService, SecurityProperties properties, ApiErrorWriter errorWriter) {
        this.rateLimitService = rateLimitService;
        this.properties = properties;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String path = request.getRequestURI();
            String clientKey = clientKey(request);
            RateLimitService.RateCheck check = null;

            if (path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/register")) {
                check = rateLimitService.check("auth:" + clientKey, properties.authRateLimit(), properties.rateLimitWindowSeconds());
            } else if (path.matches("^/api/v1/tracks/[^/]+/comments$")) {
                AppUserPrincipal principal = AppUserPrincipal.current();
                String subject = principal != null ? "u:" + principal.id() : "ip:" + clientKey;
                check = rateLimitService.check("comment:" + subject, properties.commentRateLimit(), properties.rateLimitWindowSeconds());
            }

            if (check != null && !check.allowed()) {
                errorWriter.write(request, response, 429,
                        new ErrorBody("RATE_LIMITED", "请求过于频繁，请稍后再试", null), check.retryAfterSeconds());
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    /** 获取客户端 IP 标识（直接使用 request.getRemoteAddr() 真实对端地址，不信任可伪造的 X-Forwarded-For 头）。 */
    private String clientKey(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        return remote == null || remote.isBlank() ? "unknown" : remote;
    }
}

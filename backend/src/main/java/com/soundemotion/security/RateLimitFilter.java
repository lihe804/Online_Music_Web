package com.soundemotion.security;

import com.soundemotion.common.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final SecurityProperties properties;
    private final ApiErrorWriter errorWriter;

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

    private String clientKey(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        return remote == null || remote.isBlank() ? "unknown" : remote;
    }
}

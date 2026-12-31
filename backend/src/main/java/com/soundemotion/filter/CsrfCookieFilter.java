package com.soundemotion.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * CSRF Cookie 触发下发过滤器（挂载在 Spring Security CsrfFilter 之后）。
 *
 * <p>原理：Spring Security 默认采用“延迟加载”策略，若 Controller 方法签名里没有直接注入 CsrfToken 参数，
 * 就不会主动把 CSRF Token 写入 Cookie。这里主动调用 csrfToken.getToken() 触发 Token 生成，
 * 保证前端在调用 GET /api/v1/auth/me 等任意接口后，浏览器里都能稳定拿到 XSRF-TOKEN Cookie。</p>
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (csrfToken != null) {
            // 触发 CsrfFilter 内部保存 token 到 Cookie 的动作
            csrfToken.getToken();
        }
        filterChain.doFilter(request, response);
    }
}

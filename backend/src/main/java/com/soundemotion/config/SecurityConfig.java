package com.soundemotion.config;

import com.soundemotion.common.result.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.exception.ApiErrorWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import com.soundemotion.filter.ApiRequestGuardFilter;
import com.soundemotion.filter.CsrfCookieFilter;
import com.soundemotion.filter.RateLimitFilter;
import com.soundemotion.service.RateLimitService;

/**
 * Spring Security 核心安全配置：定义密码加密器、Session 认证上下文存储、跨域 CORS、
 * CSRF 防护、URL 权限规则以及各安全过滤器的挂载顺序。
 *
 * <p>注：本类文件位于 config/ 目录下，但包名为 com.soundemotion.security，与 filter/principal 等安全组件放在一起，
 * Spring Boot 按包扫描不受影响。</p>
 */
@Configuration
public class SecurityConfig {

    /**
     * BCrypt 密码编码器 Bean，强度 cost=12（约 2^12 轮哈希，兼顾安全性与登录响应耗时）。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * 基于 HttpSession 的 SecurityContext 仓库：用户登录后认证信息保存在服务端 Session 中，Cookie 只存 SessionId。
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * 动态 CORS 跨域配置：放行配置的 allowedOrigins（如前端 Vite 开发地址 http://localhost:5173），
     * 同时自动放行“与后端同源的请求来源”，允许携带 Cookie（allowCredentials=true）。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        return request -> {
            CorsConfiguration configuration = new CorsConfiguration();
            List<String> origins = new java.util.ArrayList<>(properties.allowedOrigins());
            // 计算当前请求自身的 Origin，实现同源自动白名单（例如直接把前端打包交给后端托管或同端口访问时）
            String scheme = request.getScheme();
            int defaultPort = "https".equalsIgnoreCase(scheme) ? 443 : 80;
            String ownOrigin = scheme + "://" + request.getServerName()
                    + (request.getServerPort() != defaultPort ? ":" + request.getServerPort() : "");
            if (!origins.contains(ownOrigin)) {
                origins.add(ownOrigin);
            }
            configuration.setAllowedOrigins(origins);
            configuration.setAllowCredentials(true);
            configuration.setAllowedMethods(List.of("GET", "POST", "DELETE", "OPTIONS"));
            configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "X-Requested-With", "Accept"));
            configuration.setExposedHeaders(List.of("X-Request-Id", "Retry-After"));
            configuration.setMaxAge(3600L);
            return configuration;
        };
    }

    /**
     * 构建 Spring Security 主过滤器链。
     *
     * <p>CSRF 采用 Double Submit Cookie 模式：服务端下发非 HttpOnly 的 XSRF-TOKEN Cookie，
     * 前端 JS 读取后放到请求头 X-XSRF-TOKEN 中随 POST/DELETE 发送，服务端比对一致才放行。</p>
     *
     * <p>过滤器顺序（自定义部分）：ApiRequestGuardFilter（来源/大小拦截，在 CORS 之前） ->
     * CsrfCookieFilter（确保 Cookie 下发，在 CsrfFilter 之后） -> RateLimitFilter（限流，在 CSRF 之后）。</p>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SecurityContextRepository securityContextRepository,
                                                   CorsConfigurationSource corsConfigurationSource,
                                                   SecurityProperties properties,
                                                   RateLimitService rateLimitService,
                                                   ApiErrorWriter errorWriter) throws Exception {
        CookieCsrfTokenRepository cookieRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        cookieRepository.setCookieName("XSRF-TOKEN");
        cookieRepository.setCookiePath("/");
        cookieRepository.setHeaderName("X-XSRF-TOKEN");
        CsrfTokenRepository csrfTokenRepository = new SecureAwareCsrfTokenRepository(cookieRepository, properties.secureCookies());

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session.sessionFixation().changeSessionId())
                .requestCache(AbstractHttpConfigurer::disable)
                // 关闭默认表单登录、HTTP Basic、默认 Logout 和 RequestCache，统一使用我们自己的 REST JSON 接口
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // 公开 GET 接口：首页、曲库、详情、歌词、当前登录状态、评论列表
                        .requestMatchers(HttpMethod.GET, "/api/v1/home", "/api/v1/tracks", "/api/v1/tracks/*",
                                "/api/v1/tracks/*/lyric", "/api/v1/auth/me", "/api/v1/tracks/*/comments").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tracks/*/comments").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/comments/*").authenticated()
                        .requestMatchers("/media/**", "/error").permitAll()
                        .anyRequest().permitAll())
                .exceptionHandling(exceptions -> exceptions
                        // 未登录访问受保护接口 -> 401 JSON（默认会跳登录页，这里改成 JSON 返回）
                        .authenticationEntryPoint((request, response, authException) ->
                                errorWriter.write(request, response, HttpStatus.UNAUTHORIZED.value(), "UNAUTHORIZED", "请先登录后再操作"))
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            if (accessDeniedException instanceof CsrfException) {
                                errorWriter.write(request, response, HttpStatus.FORBIDDEN.value(), "CSRF_INVALID", "CSRF 令牌缺失或无效");
                            } else {
                                errorWriter.write(request, response, HttpStatus.FORBIDDEN.value(), "FORBIDDEN", "没有执行该操作的权限");
                            }
                        }))
                .addFilterBefore(new ApiRequestGuardFilter(properties.maxRequestBodyBytes(), properties, errorWriter),
                        org.springframework.web.filter.CorsFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .addFilterAfter(new RateLimitFilter(rateLimitService, properties, errorWriter), CsrfCookieFilter.class);

        return http.build();
    }

    /**
     * 内部包装类：为 CookieCsrfTokenRepository 下发的 Set-Cookie 响应头补齐 SameSite=Lax 和按需的 Secure 属性，
     * 保证现代浏览器（Chrome/Safari）在跨端口联调或 HTTPS 生产环境下正确处理 CSRF Cookie。
     */
    private static final class SecureAwareCsrfTokenRepository implements CsrfTokenRepository {

        private final CookieCsrfTokenRepository delegate;
        private final boolean secureCookies;

        private SecureAwareCsrfTokenRepository(CookieCsrfTokenRepository delegate, boolean secureCookies) {
            this.delegate = delegate;
            this.secureCookies = secureCookies;
        }

        /**
         * 生成新的 CSRF Token（委托给标准 CookieCsrfTokenRepository 生成）。
         *
         * @param request 当前 HTTP 请求
         * @return 新生成的 CSRF Token
         */
        @Override
        public CsrfToken generateToken(HttpServletRequest request) {
            return delegate.generateToken(request);
        }

        /**
         * 保存 CSRF Token 到响应 Cookie：通过包装响应对象自动附加 SameSite=Lax（按需附加 Secure）。
         *
         * @param token    要保存的 CSRF Token
         * @param request  当前 HTTP 请求
         * @param response 当前 HTTP 响应
         */
        @Override
        public void saveToken(CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
            delegate.saveToken(token, request, wrapResponse(response));
        }

        /**
         * 从请求 Cookie 中读取已保存的 CSRF Token。
         *
         * @param request 当前 HTTP 请求
         * @return 已保存的 CSRF Token，不存在时返回 null
         */
        @Override
        public CsrfToken loadToken(HttpServletRequest request) {
            return delegate.loadToken(request);
        }

        /** 包装 HttpServletResponse，拦截写 Set-Cookie 头的时机并附加 SameSite/Secure 属性。 */
        private HttpServletResponse wrapResponse(HttpServletResponse response) {
            return new HttpServletResponseWrapper(response) {
                private String decorate(String value) {
                    if (value == null) {
                        return null;
                    }
                    String lower = value.toLowerCase();
                    String result = lower.contains("samesite=") ? value : value + "; SameSite=Lax";
                    if (secureCookies && !lower.contains("; secure")) {
                        result = result + "; Secure";
                    }
                    return result;
                }

                /**
                 * 重写 setHeader：写入 Set-Cookie 时自动补充 SameSite/Secure 安全属性。
                 *
                 * @param name  响应头名称
                 * @param value 响应头值
                 */
                @Override
                public void setHeader(String name, String value) {
                    super.setHeader(name, "Set-Cookie".equalsIgnoreCase(name) ? decorate(value) : value);
                }

                /**
                 * 重写 addHeader：追加 Set-Cookie 时同样自动补充 SameSite/Secure 安全属性。
                 *
                 * @param name  响应头名称
                 * @param value 响应头值
                 */
                @Override
                public void addHeader(String name, String value) {
                    super.addHeader(name, "Set-Cookie".equalsIgnoreCase(name) ? decorate(value) : value);
                }
            };
        }
    }
}

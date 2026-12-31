package com.soundemotion.security;

import com.soundemotion.common.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.ApiErrorWriter;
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

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        return request -> {
            CorsConfiguration configuration = new CorsConfiguration();
            List<String> origins = new java.util.ArrayList<>(properties.allowedOrigins());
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
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/home", "/api/v1/tracks", "/api/v1/tracks/*",
                                "/api/v1/tracks/*/lyric", "/api/v1/auth/me", "/api/v1/tracks/*/comments").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tracks/*/comments").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/comments/*").authenticated()
                        .requestMatchers("/media/**", "/error").permitAll()
                        .anyRequest().permitAll())
                .exceptionHandling(exceptions -> exceptions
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

    private static final class SecureAwareCsrfTokenRepository implements CsrfTokenRepository {

        private final CookieCsrfTokenRepository delegate;
        private final boolean secureCookies;

        private SecureAwareCsrfTokenRepository(CookieCsrfTokenRepository delegate, boolean secureCookies) {
            this.delegate = delegate;
            this.secureCookies = secureCookies;
        }

        @Override
        public CsrfToken generateToken(HttpServletRequest request) {
            return delegate.generateToken(request);
        }

        @Override
        public void saveToken(CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
            delegate.saveToken(token, request, wrapResponse(response));
        }

        @Override
        public CsrfToken loadToken(HttpServletRequest request) {
            return delegate.loadToken(request);
        }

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

                @Override
                public void setHeader(String name, String value) {
                    super.setHeader(name, "Set-Cookie".equalsIgnoreCase(name) ? decorate(value) : value);
                }

                @Override
                public void addHeader(String name, String value) {
                    super.addHeader(name, "Set-Cookie".equalsIgnoreCase(name) ? decorate(value) : value);
                }
            };
        }
    }
}

package com.soundemotion.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 安全配置属性映射（对应配置文件 app.security.*）。
 *
 * @param allowedOrigins         允许跨域/跨源提交请求的 Origin 白名单列表
 * @param secureCookies          是否给 Session 和 CSRF Cookie 设置 Secure 属性（仅 HTTPS 传输；本地 HTTP 联调为 false，生产为 true）
 * @param cursorSecret           评论游标 HMAC-SHA256 签名密钥
 * @param maxRequestBodyBytes    单次请求体最大允许字节数（默认 65536 即 64KB）
 * @param authRateLimit          窗口内登录/注册接口单 IP 允许最大请求次数
 * @param commentRateLimit       窗口内评论接口单用户/单 IP 允许最大请求次数
 * @param rateLimitWindowSeconds 限流时间窗口长度（秒，默认 60）
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        List<String> allowedOrigins,
        boolean secureCookies,
        String cursorSecret,
        int maxRequestBodyBytes,
        int authRateLimit,
        int commentRateLimit,
        long rateLimitWindowSeconds
) {
    /**
     * 紧凑构造器：将配置中的不可变集合做防御性拷贝，并为未配置或非法的数值提供安全默认值。
     */
    public SecurityProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        maxRequestBodyBytes = maxRequestBodyBytes > 0 ? maxRequestBodyBytes : 65536;
        rateLimitWindowSeconds = rateLimitWindowSeconds > 0 ? rateLimitWindowSeconds : 60;
    }
}

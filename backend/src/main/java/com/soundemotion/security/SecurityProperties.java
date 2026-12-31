package com.soundemotion.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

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
    public SecurityProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        maxRequestBodyBytes = maxRequestBodyBytes > 0 ? maxRequestBodyBytes : 65536;
        rateLimitWindowSeconds = rateLimitWindowSeconds > 0 ? rateLimitWindowSeconds : 60;
    }
}

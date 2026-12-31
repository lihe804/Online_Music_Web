package com.soundemotion.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);

    private final MediaProperties mediaProperties;

    public WebConfig(MediaProperties mediaProperties) {
        this.mediaProperties = mediaProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if ("oss".equalsIgnoreCase(mediaProperties.provider())) {
            return;
        }
        String audioLocation = resolveMediaLocation(mediaProperties.audioDir(), "音频");
        String coverLocation = resolveMediaLocation(mediaProperties.coverDir(), "封面");

        registry.addResourceHandler("/media/audio/**")
                .addResourceLocations(audioLocation)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
        registry.addResourceHandler("/media/covers/**")
                .addResourceLocations(coverLocation)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
    }

    private String resolveMediaLocation(String configuredDir, String label) {
        Path dir;
        if (configuredDir != null && !configuredDir.isBlank()) {
            dir = Paths.get(configuredDir.trim());
        } else if (Files.isDirectory(Paths.get("frontend", "music"))) {
            dir = Paths.get("frontend", "music");
        } else {
            dir = Paths.get("..", "frontend", "music");
        }
        Path absolute = dir.toAbsolutePath().normalize();
        if (!Files.isDirectory(absolute)) {
            log.warn("{}目录不存在: {}（可通过 MEDIA_*_DIR 环境变量指定）", label, absolute);
        }
        String uri = absolute.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}

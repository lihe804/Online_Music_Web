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
import com.soundemotion.controller.OssMediaController;

/**
 * Web MVC 配置：当媒体存储模式为本地磁盘（app.media.provider=local）时，
 * 把本地音频和封面目录映射为 /media/audio/** 与 /media/covers/** 静态资源路径（带 7 天浏览器缓存）。
 *
 * <p>当 provider=oss 时本方法直接跳过映射，改由 OssMediaController 拦截 /media/** 做私有桶鉴权流式代理。</p>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);

    private final MediaProperties mediaProperties;

    /**
     * 构造 Web 配置。
     *
     * @param mediaProperties 媒体配置属性
     */
    public WebConfig(MediaProperties mediaProperties) {
        this.mediaProperties = mediaProperties;
    }

    /**
     * 注册本地静态媒体资源映射。
     */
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

    /**
     * 解析媒体目录绝对路径并转成 Spring Resource 可识别的 file: URI（末尾确保带斜杠）。
     * 未显式配置时，依次尝试工作目录下的 frontend/music 和上级目录的 frontend/music（兼容在 backend/ 或项目根启动）。
     */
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

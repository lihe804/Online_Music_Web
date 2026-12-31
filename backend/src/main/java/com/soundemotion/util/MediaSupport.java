package com.soundemotion.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * 媒体处理通用工具类：负责本地媒体目录定位、MIME Content-Type 推断、文件名安全校验与 OSS Endpoint 格式化。
 */
public final class MediaSupport {

    private MediaSupport() {
        // 纯静态工具类，禁止实例化
    }

    /**
     * 解析本地媒体根目录为规范化后的绝对路径。
     * 未显式指定目录时，优先查找当前工作目录的 frontend/music，其次查找上级目录的 frontend/music。
     *
     * @param configuredDir 配置的媒体目录路径（可为空）
     * @return 规范化后的绝对 Path
     */
    public static Path resolveLocalDir(String configuredDir) {
        Path dir;
        if (configuredDir != null && !configuredDir.isBlank()) {
            dir = Paths.get(configuredDir.trim());
        } else if (Files.isDirectory(Paths.get("frontend", "music"))) {
            dir = Paths.get("frontend", "music");
        } else {
            dir = Paths.get("..", "frontend", "music");
        }
        return dir.toAbsolutePath().normalize();
    }

    /**
     * 根据文件扩展名推断 HTTP Content-Type（MIME 类型），使浏览器能正确识别音频或图片。
     *
     * @param filename 文件名
     * @return MIME 类型字符串（未知扩展名返回 application/octet-stream）
     */
    public static String contentTypeOf(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".mp3")) {
            return "audio/mpeg";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".flac")) {
            return "audio/flac";
        }
        if (lower.endsWith(".wav")) {
            return "audio/wav";
        }
        return "application/octet-stream";
    }

    /**
     * 校验文件名是否安全（防止目录遍历攻击 ../ 或恶意子路径拼接 OSS Key）。
     *
     * @param filename 待检查的文件名
     * @return 非空且不含路径分隔符 /、反斜杠 \ 和 .. 时返回 true
     */
    public static boolean isSafeFileName(String filename) {
        return filename != null
                && !filename.isBlank()
                && !filename.contains("/")
                && !filename.contains("\\")
                && !filename.contains("..");
    }

    /**
     * 规范化 OSS Endpoint 地址：去首尾空白、去末尾斜杠、未写协议头时自动补 https://。
     *
     * @param endpoint 原始配置的 OSS Endpoint
     * @return 以 https:// 或 http:// 开头的规范域名
     */
    public static String normalizedHttpsEndpoint(String endpoint) {
        String value = endpoint == null ? "" : endpoint.trim();
        if (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "https://" + value;
        }
        return value;
    }
}

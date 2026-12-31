package com.soundemotion.media;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public final class MediaSupport {

    private MediaSupport() {
    }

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

    public static boolean isSafeFileName(String filename) {
        return filename != null
                && !filename.isBlank()
                && !filename.contains("/")
                && !filename.contains("\\")
                && !filename.contains("..");
    }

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

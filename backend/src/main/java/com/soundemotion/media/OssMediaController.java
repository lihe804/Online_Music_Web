package com.soundemotion.media;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.ObjectMetadata;
import com.soundemotion.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.soundemotion.config.MediaProperties;

@RestController
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class OssMediaController {

    private static final Logger log = LoggerFactory.getLogger(OssMediaController.class);

    private final OSS ossClient;
    private final String bucket;
    private final String keyPrefix;

    public OssMediaController(OSS ossClient, MediaProperties mediaProperties) {
        this.ossClient = ossClient;
        this.bucket = mediaProperties.oss().bucket();
        this.keyPrefix = mediaProperties.oss().keyPrefix();
    }

    @GetMapping("/media/audio/{filename}")
    public void audio(@PathVariable String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        serve("audio", filename, request, response);
    }

    @GetMapping("/media/covers/{filename}")
    public void cover(@PathVariable String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        serve("covers", filename, request, response);
    }

    private void serve(String category, String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!MediaSupport.isSafeFileName(filename)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "媒体资源不存在");
        }
        String key = keyPrefix + "/" + category + "/" + filename;

        ObjectMetadata metadata;
        try {
            metadata = ossClient.getObjectMetadata(bucket, key);
        } catch (OSSException ex) {
            throw mapOssError(ex, key);
        } catch (ClientException ex) {
            log.warn("OSS 元数据请求失败 key={}: {}", key, ex.getMessage());
            throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "OSS_UPSTREAM_TIMEOUT", "对象存储响应超时，请稍后重试");
        }

        long total = metadata.getContentLength();
        ByteRange range = parseRange(request.getHeader("Range"), total);
        if (range.unsatisfiable()) {
            response.setStatus(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.value());
            response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + total);
            response.setContentLengthLong(0);
            return;
        }

        String contentType = metadata.getContentType();
        if (contentType == null || contentType.isBlank() || "application/octet-stream".equalsIgnoreCase(contentType)) {
            contentType = MediaSupport.contentTypeOf(filename);
        }

        response.setStatus(range.partial() ? HttpStatus.PARTIAL_CONTENT.value() : HttpStatus.OK.value());
        response.setContentType(contentType);
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "public, max-age=604800");
        response.setHeader(HttpHeaders.CONTENT_LENGTH, Long.toString(range.length()));
        if (range.partial()) {
            response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes " + range.start() + "-" + range.end() + "/" + total);
        }
        if (metadata.getETag() != null && !metadata.getETag().isBlank()) {
            String etag = metadata.getETag();
            if (!etag.startsWith("\"")) {
                etag = "\"" + etag + "\"";
            }
            response.setHeader(HttpHeaders.ETAG, etag);
        }

        if ("HEAD".equalsIgnoreCase(request.getMethod())) {
            return;
        }

        GetObjectRequest getRequest = new GetObjectRequest(bucket, key);
        if (range.partial()) {
            getRequest.setRange(range.start(), range.end());
        }
        try (OSSObject ossObject = ossClient.getObject(getRequest);
             InputStream input = ossObject.getObjectContent()) {
            byte[] buffer = new byte[16 * 1024];
            long remaining = range.length();
            int read;
            while (remaining > 0 && (read = input.read(buffer, 0, (int) Math.min(buffer.length, remaining))) != -1) {
                response.getOutputStream().write(buffer, 0, read);
                remaining -= read;
            }
            response.getOutputStream().flush();
        } catch (OSSException ex) {
            log.warn("OSS 对象读取中断 key={}: {}", key, ex.getErrorCode());
        } catch (ClientException ex) {
            log.warn("OSS 客户端流中断 key={}: {}", key, ex.getMessage());
        } catch (IOException ex) {
            // 浏览器切歌/暂停会主动断开连接，属正常情况。
            log.debug("客户端媒体连接提前关闭 key={}: {}", key, ex.getMessage());
        }
    }

    private ApiException mapOssError(OSSException ex, String key) {
        String code = ex.getErrorCode();
        if ("NoSuchKey".equals(code) || "NoSuchObject".equals(code)) {
            return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "媒体资源不存在");
        }
        log.error("OSS 对象读取失败 key={} errorCode={}", key, code);
        return new ApiException(HttpStatus.BAD_GATEWAY, "OSS_UPSTREAM_ERROR", "对象存储读取失败");
    }

    static ByteRange parseRange(String header, long total) {
        if (header == null || header.isBlank()) {
            return new ByteRange(0, Math.max(0, total - 1), total, false, false);
        }
        String trimmed = header.trim();
        if (!trimmed.startsWith("bytes=") || trimmed.contains(",")) {
            return ByteRange.invalid(total);
        }
        String spec = trimmed.substring(6).trim();
        try {
            int dash = spec.indexOf('-');
            if (dash < 0) return ByteRange.invalid(total);
            String left = spec.substring(0, dash).trim();
            String right = spec.substring(dash + 1).trim();
            if (total <= 0) return ByteRange.invalid(total);

            long start;
            long end;
            if (left.isEmpty()) {
                long suffix = Long.parseLong(right);
                if (suffix <= 0) return ByteRange.invalid(total);
                start = Math.max(0, total - suffix);
                end = total - 1;
            } else {
                start = Long.parseLong(left);
                if (start < 0 || start >= total) return ByteRange.invalid(total);
                end = right.isEmpty() ? total - 1 : Math.min(total - 1, Long.parseLong(right));
                if (end < start) return ByteRange.invalid(total);
            }
            return new ByteRange(start, end, end - start + 1, true, false);
        } catch (NumberFormatException ex) {
            return ByteRange.invalid(total);
        }
    }

    record ByteRange(long start, long end, long length, boolean partial, boolean unsatisfiable) {
        static ByteRange invalid(long total) {
            return new ByteRange(0, 0, 0, false, true);
        }
    }
}

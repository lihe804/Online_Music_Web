package com.soundemotion.controller;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.ObjectMetadata;
import com.soundemotion.common.exception.ApiException;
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
import com.soundemotion.config.MediaOssConfig;
import com.soundemotion.config.WebConfig;
import com.soundemotion.util.MediaSupport;

/**
 * 私有 OSS 媒体代理控制器（同时也是媒体模块的 Controller 类）。
 *
 * <p>背景：阿里云 Bucket online-music-web 是“私有读写”权限，外部无法直接用 URL 下载。
 * 本控制器在后端持有 AK/SK 向 OSS 拉取流，再转发给浏览器，实现安全流式代理，且支持 HTTP Range
 * 分段请求（音频拖动进度条 seek 播放、封面加载缓存 ETag 都依赖它）。</p>
 *
 * <p>仅在 app.media.provider=oss 时生效；local 模式由 WebConfig 静态资源映射接管。</p>
 */
@RestController
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class OssMediaController {

    private static final Logger log = LoggerFactory.getLogger(OssMediaController.class);

    private final OSS ossClient;
    private final String bucket;
    private final String keyPrefix;

    /**
     * 构造 OSS 代理控制器。
     *
     * @param ossClient      阿里云 OSS SDK 客户端（MediaOssConfig 注入）
     * @param mediaProperties 媒体配置（读取 bucket 名称与 key 前缀）
     */
    public OssMediaController(OSS ossClient, MediaProperties mediaProperties) {
        this.ossClient = ossClient;
        this.bucket = mediaProperties.oss().bucket();
        this.keyPrefix = mediaProperties.oss().keyPrefix();
    }

    /**
     * 音频流代理接口：GET /media/audio/{filename}。
     */
    @GetMapping("/media/audio/{filename}")
    public void audio(@PathVariable String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        serve("audio", filename, request, response);
    }

    /**
     * 封面图片代理接口：GET /media/covers/{filename}。
     */
    @GetMapping("/media/covers/{filename}")
    public void cover(@PathVariable String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        serve("covers", filename, request, response);
    }

    /**
     * 私有核心代理逻辑：校验文件名 -> 查 OSS 元信息 -> 解析浏览器 Range 请求头 ->
     * 设置状态码(200/206/416)和响应头(Content-Range/Length/ETag) -> 分块拷贝数据流回浏览器。
     *
     * @param category 资源类别子目录（audio 或 covers）
     * @param filename 文件名
     * @param request  HTTP 请求
     * @param response HTTP 响应
     * @throws IOException 写出响应流异常
     */
    private void serve(String category, String filename, HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!MediaSupport.isSafeFileName(filename)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "媒体资源不存在");
        }
        String key = keyPrefix + "/" + category + "/" + filename;

        // 1. 先取对象元数据（文件大小、Content-Type、ETag），不下载文件体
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
            // Range 越界或格式非法：按 RFC 7233 返回 416 及 Content-Range: bytes */total
            response.setStatus(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.value());
            response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + total);
            response.setContentLengthLong(0);
            return;
        }

        String contentType = metadata.getContentType();
        if (contentType == null || contentType.isBlank() || "application/octet-stream".equalsIgnoreCase(contentType)) {
            contentType = MediaSupport.contentTypeOf(filename);
        }

        // 2. 设置代理响应头：分段请求返回 206 Partial Content，完整请求返回 200 OK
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

        // 3. 向 OSS 请求对应字节区间（部分请求时通过 setRange 让 OSS 只传需要的字节，节省带宽）并流式转发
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
            // 浏览器切歌/暂停会主动断开 TCP 连接（Broken pipe），属于正常交互行为，不记错误日志。
            log.debug("客户端媒体连接提前关闭 key={}: {}", key, ex.getMessage());
        }
    }

    /**
     * 将 OSS 服务端错误码映射为统一业务异常（NoSuchKey -> 404，其余 -> 502 Bad Gateway）。
     */
    private ApiException mapOssError(OSSException ex, String key) {
        String code = ex.getErrorCode();
        if ("NoSuchKey".equals(code) || "NoSuchObject".equals(code)) {
            return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "媒体资源不存在");
        }
        log.error("OSS 对象读取失败 key={} errorCode={}", key, code);
        return new ApiException(HttpStatus.BAD_GATEWAY, "OSS_UPSTREAM_ERROR", "对象存储读取失败");
    }

    /**
     * 解析 HTTP Range 请求头（如 bytes=0-1023、bytes=1024-、bytes=-500 末尾 500 字节）。
     *
     * @param header 浏览器传入的 Range 头值
     * @param total  文件总字节数
     * @return 解析后的区间描述（partial=true 表示有效分段区间；unsatisfiable=true 表示越界应返回 416）
     */
    static ByteRange parseRange(String header, long total) {
        if (header == null || header.isBlank()) {
            return new ByteRange(0, Math.max(0, total - 1), total, false, false);
        }
        String trimmed = header.trim();
        // 仅支持单段范围请求（不支持 RFC 中极少用到的多段 multipart/byteranges）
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
                // 后缀形式 bytes=-N：取文件末尾 N 字节
                long suffix = Long.parseLong(right);
                if (suffix <= 0) return ByteRange.invalid(total);
                start = Math.max(0, total - suffix);
                end = total - 1;
            } else {
                // 标准形式 bytes=START-END 或 bytes=START-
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

    /**
     * 字节区间记录。
     *
     * @param start        起始字节偏移（含）
     * @param end          结束字节偏移（含）
     * @param length       区间总长度（字节数）
     * @param partial      是否为分段响应（206）
     * @param unsatisfiable 区间是否不可满足（416）
     */
    record ByteRange(long start, long end, long length, boolean partial, boolean unsatisfiable) {
        /** 构造不可满足的区间标记。 */
        static ByteRange invalid(long total) {
            return new ByteRange(0, 0, 0, false, true);
        }
    }
}

package com.soundemotion.filter;

import com.soundemotion.common.exception.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;
import com.soundemotion.common.exception.GlobalExceptionHandler;
import com.soundemotion.config.SecurityProperties;

/**
 * API 请求前置守卫过滤器（挂载在 Spring Security 过滤器链最前端，早于 CORS 和 CSRF 处理）。
 *
 * <p>承担两道防线：
 * 1. 来源校验（CSRF 纵深防御）：对 /api/ 下的 POST/DELETE 等写请求，若浏览器携带 Origin 或 Referer 头，
 *    则校验其来源域名是否在白名单或与后端同源，恶意第三方网站跨站提交表单直接 403 CSRF_INVALID 拦截；
 * 2. 请求体大小限制：对非 GET 的 /api/ 请求限制最大字节数（默认 64KB），先用 Content-Length 预判，
 *    再通过流包装器在真实读取字节数超限时立即抛异常返回 413 PAYLOAD_TOO_LARGE，防超大 JSON 撑爆内存。</p>
 */
public class ApiRequestGuardFilter extends OncePerRequestFilter {

    private final int maxBytes;
    private final SecurityProperties properties;
    private final ApiErrorWriter errorWriter;
    private final Set<OriginTuple> allowedOrigins;

    /**
     * 构造请求守卫。
     *
     * @param maxBytes     允许的最大请求体字节数
     * @param properties   安全配置（含 allowedOrigins 白名单）
     * @param errorWriter  错误 JSON 写出器
     */
    public ApiRequestGuardFilter(int maxBytes, SecurityProperties properties, ApiErrorWriter errorWriter) {
        this.maxBytes = maxBytes;
        this.properties = properties;
        this.errorWriter = errorWriter;
        Set<OriginTuple> origins = new HashSet<>();
        for (String allowed : properties.allowedOrigins()) {
            OriginTuple tuple = OriginTuple.parse(allowed);
            if (tuple != null) {
                origins.add(tuple);
            }
        }
        this.allowedOrigins = Set.copyOf(origins);
    }

    /**
     * 核心过滤逻辑：来源校验不通过直接返回 403；带请求体的接口套上限流包装流捕获超限异常。
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!isOriginAllowed(request)) {
            errorWriter.write(request, response, HttpServletResponse.SC_FORBIDDEN, "CSRF_INVALID", "请求来源校验失败");
            return;
        }
        if (isBodyRequest(request)) {
            long contentLength = request.getContentLengthLong();
            if (contentLength > maxBytes) {
                errorWriter.write(request, response, 413, "PAYLOAD_TOO_LARGE", "请求体过大");
                return;
            }
            try {
                filterChain.doFilter(new LimitedRequestWrapper(request, maxBytes), response);
            } catch (PayloadLimitExceededException ex) {
                errorWriter.write(request, response, 413, "PAYLOAD_TOO_LARGE", "请求体过大");
            }
            return;
        }
        filterChain.doFilter(request, response);
    }

    /**
     * 判断请求来源是否合法：
     * - 非 /api/ 路径（如 /media 静态资源）直接放行；
     * - OPTIONS 预检请求校验 Origin 头；
     * - GET/HEAD 只读请求放行；
     * - POST/PUT/PATCH/DELETE 修改请求：若带了 Origin 或 Referer，则必须是白名单或同源（未带则交给后续 CSRF Token 校验兜底）。
     */
    private boolean isOriginAllowed(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/")) {
            return true;
        }
        String method = request.getMethod();
        String originHeader = request.getHeader("Origin");
        String refererHeader = request.getHeader("Referer");

        if ("OPTIONS".equalsIgnoreCase(method)) {
            if (originHeader != null && !originHeader.isBlank()) {
                OriginTuple candidate = OriginTuple.parse(originHeader);
                return candidate != null && (allowedOrigins.contains(candidate) || sameRequestOrigin(request).equals(candidate));
            }
            return true;
        }

        boolean modifying = "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method);
        if (!modifying) {
            return true;
        }

        OriginTuple candidate = originHeader != null && !originHeader.isBlank()
                ? OriginTuple.parse(originHeader)
                : (refererHeader != null && !refererHeader.isBlank() ? OriginTuple.parse(refererHeader) : null);
        boolean originPresent = (originHeader != null && !originHeader.isBlank())
                || (refererHeader != null && !refererHeader.isBlank());
        if (!originPresent) {
            return true;
        }
        return candidate != null && (allowedOrigins.contains(candidate) || sameRequestOrigin(request).equals(candidate));
    }

    /** 计算当前请求自身的源（协议 + 主机名 + 端口）。 */
    private OriginTuple sameRequestOrigin(HttpServletRequest request) {
        return new OriginTuple(request.getScheme().toLowerCase(), request.getServerName().toLowerCase(),
                request.getServerPort());
    }

    /** 判断是否是可能携带请求体的 /api/ 非只读请求。 */
    private boolean isBodyRequest(HttpServletRequest request) {
        String method = request.getMethod();
        return request.getRequestURI().startsWith("/api/") && !"GET".equalsIgnoreCase(method)
                && !"HEAD".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method);
    }

    /**
     * 判断异常链（含被 Spring 包装成 HttpMessageNotReadableException 的原因）中是否包含“请求体超限异常”。
     * 供 GlobalExceptionHandler 准确区分是 JSON 语法错（400）还是请求太大（413）。
     *
     * @param throwable 捕获到的异常根节点
     * @return 原因链中存在 PayloadLimitExceededException 返回 true
     */
    public static boolean isLimitCause(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof PayloadLimitExceededException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /** 自定义异常：流实际读取字节数超过配置上限时抛出。 */
    public static class PayloadLimitExceededException extends IOException {
        /** 创建请求体超限异常（默认提示信息固定为英文，便于统一日志检索）。 */
        public PayloadLimitExceededException() {
            super("Request body size limit exceeded");
        }
    }

    /** 源三元组（协议、主机名、端口），用于精确比较 Origin（避免字符串前缀误判 localhost:5173.evil.com）。 */
    private record OriginTuple(String scheme, String host, int port) {
        static OriginTuple parse(String raw) {
            try {
                URI uri = URI.create(raw.trim());
                String scheme = uri.getScheme();
                String host = uri.getHost();
                if (scheme == null || host == null) {
                    return null;
                }
                scheme = scheme.toLowerCase();
                int port = uri.getPort() > 0 ? uri.getPort() : ("https".equals(scheme) ? 443 : 80);
                return new OriginTuple(scheme, host.toLowerCase(), port);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    /** 请求包装器：将原始输入流替换为计数限流输入流，并同步支持 getReader()。 */
    private static class LimitedRequestWrapper extends HttpServletRequestWrapper {

        private final int maxBytes;
        private ServletInputStream inputStream;

        LimitedRequestWrapper(HttpServletRequest request, int maxBytes) {
            super(request);
            this.maxBytes = maxBytes;
        }

        /**
         * 获取包装后的限流输入流（懒加载创建一次并复用，避免重复包装导致字节计数重置）。
         *
         * @return 带字节数上限检查的 ServletInputStream
         * @throws IOException 底层流获取异常
         */
        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (inputStream == null) {
                inputStream = new LimitedInputStream(super.getInputStream(), maxBytes);
            }
            return inputStream;
        }

        /**
         * 获取基于限流输入流包装的字符读取器（按请求字符集解码，未指定时默认 UTF-8）。
         *
         * @return 带字节数上限检查的 BufferedReader
         * @throws IOException 流读取异常
         */
        @Override
        public BufferedReader getReader() throws IOException {
            String encoding = getCharacterEncoding();
            Charset charset = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }

    /** 输入流装饰器：每次 read 时累计已读字节数，一旦超过 maxBytes 立即抛出 PayloadLimitExceededException。 */
    private static class LimitedInputStream extends ServletInputStream {

        private final ServletInputStream delegate;
        private final long maxBytes;
        private long readBytes;

        LimitedInputStream(ServletInputStream delegate, long maxBytes) {
            this.delegate = delegate;
            this.maxBytes = maxBytes;
        }

        /**
         * 逐字节读取并累计字节数，超限时抛出 PayloadLimitExceededException。
         *
         * @return 读取到的字节值（0-255），流结束返回 -1
         * @throws IOException 底层流异常或请求体超限
         */
        @Override
        public int read() throws IOException {
            int value = delegate.read();
            if (value != -1) {
                count(1);
            }
            return value;
        }

        /**
         * 批量读取到字节数组指定区间并累计字节数，超限时抛出 PayloadLimitExceededException。
         *
         * @param b   目标字节数组
         * @param off 数组起始偏移量
         * @param len 期望读取的最大字节数
         * @return 实际读取的字节数，流结束返回 -1
         * @throws IOException 底层流异常或请求体超限
         */
        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int count = delegate.read(b, off, len);
            if (count > 0) {
                count(count);
            }
            return count;
        }

        /**
         * 累加已读取字节数并判断是否超过上限。
         *
         * @param n 本次新增读取的字节数
         * @throws PayloadLimitExceededException 累计读取字节数超过 maxBytes 时抛出
         */
        private void count(int n) throws PayloadLimitExceededException {
            readBytes += n;
            if (readBytes > maxBytes) {
                throw new PayloadLimitExceededException();
            }
        }

        /**
         * 判断底层输入流是否已全部读完。
         *
         * @return 底层流读完返回 true
         */
        @Override
        public boolean isFinished() {
            return delegate.isFinished();
        }

        /**
         * 判断底层输入流当前是否有可读取的数据。
         *
         * @return 底层流可读返回 true
         */
        @Override
        public boolean isReady() {
            return delegate.isReady();
        }

        /**
         * 设置非阻塞读取监听器（直接透传给底层流，保持 Servlet 3.1 非阻塞语义一致）。
         *
         * @param readListener 非阻塞读取回调监听器
         */
        @Override
        public void setReadListener(ReadListener readListener) {
            delegate.setReadListener(readListener);
        }
    }
}

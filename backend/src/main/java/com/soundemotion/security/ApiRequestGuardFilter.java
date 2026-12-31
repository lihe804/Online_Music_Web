package com.soundemotion.security;

import com.soundemotion.common.ApiErrorWriter;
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

public class ApiRequestGuardFilter extends OncePerRequestFilter {

    private final int maxBytes;
    private final SecurityProperties properties;
    private final ApiErrorWriter errorWriter;
    private final Set<OriginTuple> allowedOrigins;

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

    private OriginTuple sameRequestOrigin(HttpServletRequest request) {
        return new OriginTuple(request.getScheme().toLowerCase(), request.getServerName().toLowerCase(),
                request.getServerPort());
    }

    private boolean isBodyRequest(HttpServletRequest request) {
        String method = request.getMethod();
        return request.getRequestURI().startsWith("/api/") && !"GET".equalsIgnoreCase(method)
                && !"HEAD".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method);
    }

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

    public static class PayloadLimitExceededException extends IOException {
        public PayloadLimitExceededException() {
            super("Request body size limit exceeded");
        }
    }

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

    private static class LimitedRequestWrapper extends HttpServletRequestWrapper {

        private final int maxBytes;
        private ServletInputStream inputStream;

        LimitedRequestWrapper(HttpServletRequest request, int maxBytes) {
            super(request);
            this.maxBytes = maxBytes;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (inputStream == null) {
                inputStream = new LimitedInputStream(super.getInputStream(), maxBytes);
            }
            return inputStream;
        }

        @Override
        public BufferedReader getReader() throws IOException {
            String encoding = getCharacterEncoding();
            Charset charset = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }

    private static class LimitedInputStream extends ServletInputStream {

        private final ServletInputStream delegate;
        private final long maxBytes;
        private long readBytes;

        LimitedInputStream(ServletInputStream delegate, long maxBytes) {
            this.delegate = delegate;
            this.maxBytes = maxBytes;
        }

        @Override
        public int read() throws IOException {
            int value = delegate.read();
            if (value != -1) {
                count(1);
            }
            return value;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int count = delegate.read(b, off, len);
            if (count > 0) {
                count(count);
            }
            return count;
        }

        private void count(int n) throws PayloadLimitExceededException {
            readBytes += n;
            if (readBytes > maxBytes) {
                throw new PayloadLimitExceededException();
            }
        }

        @Override
        public boolean isFinished() {
            return delegate.isFinished();
        }

        @Override
        public boolean isReady() {
            return delegate.isReady();
        }

        @Override
        public void setReadListener(ReadListener readListener) {
            delegate.setReadListener(readListener);
        }
    }
}

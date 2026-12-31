package com.soundemotion.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.common.ApiEnvelopes.ErrorBody;
import com.soundemotion.common.ApiEnvelopes.ErrorEnvelope;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

@Component
public class ApiErrorWriter {

    private final ObjectMapper objectMapper;

    public ApiErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, int status, String code, String message)
            throws IOException {
        write(request, response, status, new ErrorBody(code, message, null), null);
    }

    public void write(HttpServletRequest request, HttpServletResponse response, int status, ErrorBody body, Long retryAfterSeconds)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        if (retryAfterSeconds != null) {
            response.setHeader("Retry-After", Long.toString(Math.max(1, retryAfterSeconds)));
        }
        objectMapper.writeValue(response.getOutputStream(), new ErrorEnvelope(body, RequestIdFilter.currentRequestId(request)));
    }
}

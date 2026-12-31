package com.soundemotion.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public final class ApiEnvelopes {

    private ApiEnvelopes() {
    }

    public record DataEnvelope<T>(T data) {
    }

    public record ListEnvelope<T, M>(List<T> data, M meta) {
    }

    public record FieldErrorDetail(String field, String message) {
    }

    public record ErrorBody(
            String code,
            String message,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<FieldErrorDetail> details
    ) {
        public static ErrorBody of(String code, String message) {
            return new ErrorBody(code, message, null);
        }
    }

    public record ErrorEnvelope(ErrorBody error, String requestId) {
    }
}

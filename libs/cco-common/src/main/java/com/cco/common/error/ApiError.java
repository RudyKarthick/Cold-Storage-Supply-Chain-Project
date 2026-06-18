package com.cco.common.error;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;
import java.util.Objects;

public record ApiError(
        ErrorCode code,
        String message,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        Instant timestamp,
        String traceId
) {
    public ApiError {
        Objects.requireNonNull(code, "code is required");
        Objects.requireNonNull(message, "message is required");
        timestamp = timestamp == null ? Instant.now() : timestamp;
    }

    public static ApiError of(ErrorCode code, String message, String traceId) {
        return new ApiError(code, message, Instant.now(), traceId);
    }
}

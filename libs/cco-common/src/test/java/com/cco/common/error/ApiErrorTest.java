package com.cco.common.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ApiErrorTest {

    @Test
    void serializesToCanonicalJsonShape() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ApiError error = new ApiError(
                ErrorCode.UPSTREAM_UNAVAILABLE,
                "risk-service unavailable",
                Instant.parse("2026-06-10T12:00:00Z"),
                "trace-123"
        );

        String json = mapper.writeValueAsString(error);

        assertThat(json).contains("\"code\":\"UPSTREAM_UNAVAILABLE\"");
        assertThat(json).contains("\"message\":\"risk-service unavailable\"");
        assertThat(json).contains("\"timestamp\":\"2026-06-10T12:00:00Z\"");
        assertThat(json).contains("\"traceId\":\"trace-123\"");
    }
}

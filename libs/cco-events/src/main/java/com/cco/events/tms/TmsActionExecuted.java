package com.cco.events.tms;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmsActionExecuted(
        String actionId,
        String idempotencyKey,
        String containerId,
        String carrierId,
        @JsonAlias("action") String actionType,
        Status status,
        String reason,
        Instant occurredAt,
        String tmsReference,
        Map<String, Object> details
) {
    public enum Status {
        EXECUTED,
        REJECTED,
        FAILED
    }
}

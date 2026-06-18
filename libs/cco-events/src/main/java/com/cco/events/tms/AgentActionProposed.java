package com.cco.events.tms;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AgentActionProposed(
        String actionId,
        String idempotencyKey,
        String containerId,
        String carrierId,
        @JsonAlias("action") String actionType,
        Integer currentPriority,
        Integer requestedPriority,
        String destination,
        String reason,
        Instant proposedAt,
        Map<String, Object> metadata
) {
}

package com.cco.tms.domain.model;

import com.cco.events.tms.TmsActionExecuted;

import java.time.Instant;
import java.util.Map;

public record ActionOutcome(
        String idempotencyKey,
        String actionId,
        String containerId,
        String carrierId,
        String actionType,
        Status status,
        String reason,
        String tmsReference,
        Instant occurredAt,
        Map<String, Object> details
) {
    public enum Status {
        EXECUTED,
        REJECTED,
        FAILED
    }

    public TmsActionExecuted toEvent() {
        return new TmsActionExecuted(
                actionId,
                idempotencyKey,
                containerId,
                carrierId,
                actionType,
                TmsActionExecuted.Status.valueOf(status.name()),
                reason,
                occurredAt,
                tmsReference,
                details == null ? Map.of() : Map.copyOf(details)
        );
    }
}

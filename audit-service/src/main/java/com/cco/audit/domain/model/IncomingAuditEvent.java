package com.cco.audit.domain.model;

import java.time.Instant;
import java.util.Objects;

public record IncomingAuditEvent(
        String eventId,
        AuditEventType eventType,
        String containerId,
        String batchId,
        Instant eventTimestamp,
        Object payload
) {
    public IncomingAuditEvent {
        Objects.requireNonNull(eventId, "eventId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(eventTimestamp, "eventTimestamp is required");
        Objects.requireNonNull(payload, "payload is required");
    }
}

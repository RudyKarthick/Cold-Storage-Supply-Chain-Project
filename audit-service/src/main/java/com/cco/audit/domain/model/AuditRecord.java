package com.cco.audit.domain.model;

import java.time.Instant;
import java.util.Objects;

public record AuditRecord(
        long sequenceNumber,
        String eventId,
        AuditEventType eventType,
        String containerId,
        String batchId,
        Instant eventTimestamp,
        String payloadJson,
        String previousHash,
        String hash
) {
    public AuditRecord {
        if (sequenceNumber < 1) {
            throw new IllegalArgumentException("sequenceNumber must be positive");
        }
        Objects.requireNonNull(eventId, "eventId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(eventTimestamp, "eventTimestamp is required");
        Objects.requireNonNull(payloadJson, "payloadJson is required");
        Objects.requireNonNull(previousHash, "previousHash is required");
        Objects.requireNonNull(hash, "hash is required");
    }
}

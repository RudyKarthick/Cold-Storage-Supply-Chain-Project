package com.cco.ingestion.domain.model;

import java.time.Instant;

public record RawTelemetryArchive(
        Long id,
        String rawPayload,
        Instant receivedAt,
        String deviceId,
        String containerId,
        String correlationId,
        ProcessingStatus status,
        QuarantineReason quarantineReason
) {}

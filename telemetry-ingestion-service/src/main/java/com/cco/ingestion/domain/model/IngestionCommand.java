package com.cco.ingestion.domain.model;

import java.time.Instant;

public record IngestionCommand(
        Object payload,
        Instant receivedAt,
        String correlationId
) {
    public static IngestionCommand received(Object payload) {
        return new IngestionCommand(payload, Instant.now(), null);
    }
}

package com.cco.deviceregistry.domain.model;

import java.time.Instant;

public record Device(
        String deviceId,
        String containerId,
        String carrierId,
        Instant registeredAt,
        boolean active,
        Double latitude,
        Double longitude
) {
    // TODO DR-IDENT-01, SEC-IOT-01: model source-of-truth identity and ownership metadata.
}

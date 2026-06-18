package com.cco.feature.domain.model;

import java.time.Instant;

public record ValidatedReading(
        String deviceId,
        String containerId,
        String batchId,
        long sequenceNumber,
        Instant deviceTimestamp,
        double temperatureCelsius,
        double relativeHumidity,
        boolean doorOpen
) {
    public ValidatedReading {
        if (deviceTimestamp == null) {
            throw new IllegalArgumentException("deviceTimestamp is required");
        }
        if (containerId == null || containerId.isBlank()) {
            throw new IllegalArgumentException("containerId is required");
        }
    }
}

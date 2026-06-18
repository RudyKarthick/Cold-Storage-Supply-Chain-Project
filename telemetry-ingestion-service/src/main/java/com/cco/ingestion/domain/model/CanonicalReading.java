package com.cco.ingestion.domain.model;

import java.time.Instant;

/**
 * Validated, unit-normalized reading — always Celsius and decimal-degree GPS.
 */
public record CanonicalReading(
        String deviceId,
        String containerId,
        long sequenceNumber,
        Instant deviceTimestamp,
        Instant ingestedAt,
        double temperatureCelsius,
        double relativeHumidity,
        GeoPoint location,
        boolean doorOpen,
        double batteryVoltage
) {}

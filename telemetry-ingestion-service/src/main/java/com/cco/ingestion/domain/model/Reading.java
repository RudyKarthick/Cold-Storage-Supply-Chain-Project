package com.cco.ingestion.domain.model;

import java.time.Instant;

public record Reading(
        String deviceId,
        String containerId,
        long sequenceNumber,
        Instant deviceTimestamp,
        double temperature,
        TemperatureUnit temperatureUnit,
        double relativeHumidity,
        GeoPoint location,
        boolean doorOpen,
        double batteryVoltage
) {}

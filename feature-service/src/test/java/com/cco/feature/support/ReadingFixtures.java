package com.cco.feature.support;

import com.cco.feature.domain.model.ValidatedReading;

import java.time.Instant;

public final class ReadingFixtures {

    private ReadingFixtures() {}

    public static ValidatedReading reading(String containerId, Instant timestamp, double tempCelsius) {
        return reading("batch-1", containerId, timestamp, tempCelsius, 80.0, false, 1L);
    }

    public static ValidatedReading reading(String batchId,
                                           String containerId,
                                           Instant timestamp,
                                           double tempCelsius,
                                           double relativeHumidity,
                                           boolean doorOpen,
                                           long sequenceNumber) {
        return new ValidatedReading(
                "device-1",
                containerId,
                batchId,
                sequenceNumber,
                timestamp,
                tempCelsius,
                relativeHumidity,
                doorOpen
        );
    }
}

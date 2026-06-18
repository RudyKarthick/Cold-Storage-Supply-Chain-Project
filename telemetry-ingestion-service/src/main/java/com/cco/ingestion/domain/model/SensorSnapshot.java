package com.cco.ingestion.domain.model;

import java.time.Instant;
import java.util.Objects;

public record SensorSnapshot(
        Instant deviceTimestamp,
        double temperatureCelsius,
        double relativeHumidity,
        GeoPoint location,
        boolean doorOpen,
        double batteryVoltage,
        Instant frozenSince
) {
    public boolean sameSensorValues(CanonicalReading reading) {
        return Double.compare(temperatureCelsius, reading.temperatureCelsius()) == 0
                && Double.compare(relativeHumidity, reading.relativeHumidity()) == 0
                && Objects.equals(location, reading.location())
                && doorOpen == reading.doorOpen()
                && Double.compare(batteryVoltage, reading.batteryVoltage()) == 0;
    }

    public static SensorSnapshot from(CanonicalReading reading, Instant frozenSince) {
        return new SensorSnapshot(
                reading.deviceTimestamp(),
                reading.temperatureCelsius(),
                reading.relativeHumidity(),
                reading.location(),
                reading.doorOpen(),
                reading.batteryVoltage(),
                frozenSince
        );
    }
}

package com.cco.ingestion.support;

import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.model.GeoPoint;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.model.TemperatureUnit;

import java.time.Instant;
import java.util.List;

public class TelemetryFixtures {

    public static Reading validReading() {
        return new Reading("device-1", "container-1", 1L, Instant.now(),
                4.0, TemperatureUnit.CELSIUS, 80.0,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }

    public static Reading reading(long sequenceNumber, Instant timestamp, double latitude, double longitude) {
        return new Reading("device-1", "container-1", sequenceNumber, timestamp,
                4.0, TemperatureUnit.CELSIUS, 80.0,
                new GeoPoint(latitude, longitude), false, 3.7);
    }

    public static CanonicalReading canonicalReading(long sequenceNumber, Instant timestamp, double latitude, double longitude) {
        return new CanonicalReading("device-1", "container-1", sequenceNumber, timestamp, timestamp,
                4.0, 80.0, new GeoPoint(latitude, longitude), false, 3.7);
    }

    public static Reading impossibleReading() {
        return new Reading("device-bad", "container-1", 2L, Instant.now(),
                -300.0, TemperatureUnit.CELSIUS, 80.0,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }

    public static List<Reading> outOfOrderBurst() {
        var base = Instant.parse("2026-06-11T10:00:00Z");
        return List.of(
                new Reading("device-1", "container-1", 3L, base.plusSeconds(20), 4.0, TemperatureUnit.CELSIUS, 80.0, new GeoPoint(25.76, -80.19), false, 3.7),
                new Reading("device-1", "container-1", 1L, base,                 4.1, TemperatureUnit.CELSIUS, 80.0, new GeoPoint(25.76, -80.19), false, 3.7),
                new Reading("device-1", "container-1", 2L, base.plusSeconds(10), 4.05, TemperatureUnit.CELSIUS, 80.0, new GeoPoint(25.76, -80.19), false, 3.7)
        );
    }
}

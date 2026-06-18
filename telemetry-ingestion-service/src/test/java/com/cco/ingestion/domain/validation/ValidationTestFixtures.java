package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.GeoPoint;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.model.TemperatureUnit;

import java.time.Instant;

class ValidationTestFixtures {

    static Reading validReading() {
        return new Reading("device-1", "container-1", 1L, Instant.now(),
                4.0, TemperatureUnit.CELSIUS, 80.0,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }

    static Reading readingWithTemperature(double temp, TemperatureUnit unit) {
        return new Reading("device-1", "container-1", 1L, Instant.now(),
                temp, unit, 80.0,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }

    static Reading readingWithHumidity(double rh) {
        return new Reading("device-1", "container-1", 1L, Instant.now(),
                4.0, TemperatureUnit.CELSIUS, rh,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }

    static Reading readingWithDeviceId(String deviceId) {
        return new Reading(deviceId, "container-1", 1L, Instant.now(),
                4.0, TemperatureUnit.CELSIUS, 80.0,
                new GeoPoint(25.7617, -80.1918), false, 3.7);
    }
}

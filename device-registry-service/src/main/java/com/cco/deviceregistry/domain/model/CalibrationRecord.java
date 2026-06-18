package com.cco.deviceregistry.domain.model;

import java.time.Instant;

public record CalibrationRecord(
        String calibrationId,
        String deviceId,
        Instant calibratedAt,
        String sensorType,
        String result,
        String technician
) {
    // TODO DR-CAL-01, REG-AUD-01: preserve calibration history for audit and sensor trust.
}

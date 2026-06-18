package com.cco.deviceregistry.domain.model;

import java.time.Instant;
import java.util.Map;

public record DeviceAlert(
        String alertId,
        String deviceId,
        String containerId,
        AlertType type,
        Instant detectedAt,
        Map<String, Object> details
) {
    // TODO EC-SEN-01, EC-SEN-07, EC-SEN-02: emit device-level safety and liveness alerts.
}

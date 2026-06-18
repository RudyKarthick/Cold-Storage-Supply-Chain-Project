package com.cco.events.device;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DeviceAlert(
        String alertId,
        String deviceId,
        String containerId,
        @JsonAlias("alertType") AlertType type,
        @JsonAlias("occurredAt") Instant detectedAt,
        Map<String, Object> details,
        String reason
) {
    public enum AlertType {
        TELEMETRY_LOST,
        LOW_BATTERY,
        FROZEN_SENSOR
    }
}

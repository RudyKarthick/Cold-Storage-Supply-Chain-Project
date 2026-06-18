package com.cco.risk.domain.model;

import java.time.Instant;

public record DeviceAlert(
        String alertId,
        String deviceId,
        String containerId,
        String alertType,
        Instant occurredAt,
        String reason
) {
}

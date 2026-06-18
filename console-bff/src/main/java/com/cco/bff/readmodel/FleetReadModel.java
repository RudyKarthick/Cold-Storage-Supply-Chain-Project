package com.cco.bff.readmodel;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;

import java.time.Instant;

public record FleetReadModel(
        String containerId,
        RiskLevel riskLevel,
        String lastPredictionId,
        Instant riskUpdatedAt,
        boolean telemetryLost,
        DeviceAlert.AlertType latestAlertType,
        Instant latestAlertAt,
        Double latitude,
        Double longitude
) {
}

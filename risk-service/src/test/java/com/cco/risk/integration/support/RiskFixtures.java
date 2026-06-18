package com.cco.risk.integration.support;

import java.time.Instant;
import java.util.Map;

public final class RiskFixtures {

    private RiskFixtures() {
    }

    public static Map<String, Object> prediction(String predictionId, String containerId, double pointHours) {
        return Map.of(
                "predictionId", predictionId,
                "containerId", containerId,
                "batchId", "batch-" + containerId,
                "pointEstimateHours", pointHours,
                "lowerBoundHours", Math.max(0.0, pointHours - 1.0),
                "upperBoundHours", pointHours + 1.0,
                "confidence", 0.85,
                "modelVersion", "it-model",
                "predictedAt", Instant.now().toString()
        );
    }

    public static Map<String, Object> telemetryLost(String alertId, String containerId) {
        return Map.of(
                "alertId", alertId,
                "deviceId", "device-" + containerId,
                "containerId", containerId,
                "alertType", "TELEMETRY_LOST",
                "occurredAt", Instant.now().toString(),
                "reason", "silent"
        );
    }
}

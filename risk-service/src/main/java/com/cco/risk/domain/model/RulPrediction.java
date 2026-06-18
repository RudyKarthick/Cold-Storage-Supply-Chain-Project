package com.cco.risk.domain.model;

import java.time.Instant;
import java.util.UUID;

public record RulPrediction(
        String predictionId,
        String containerId,
        String batchId,
        double pointEstimateHours,
        double lowerBoundHours,
        double upperBoundHours,
        double confidence,
        String modelVersion,
        Instant predictedAt
) {
    public RulPrediction {
        if (predictionId == null || predictionId.isBlank()) {
            predictionId = UUID.randomUUID().toString();
        }
        if (predictedAt == null) {
            predictedAt = Instant.now();
        }
    }
}

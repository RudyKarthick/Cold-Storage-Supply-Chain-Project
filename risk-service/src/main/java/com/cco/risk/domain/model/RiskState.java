package com.cco.risk.domain.model;

import java.time.Instant;

public record RiskState(
        String containerId,
        RiskLevel level,
        String lastPredictionId,
        Instant updatedAt
) {
    public static RiskState initial(String containerId) {
        return new RiskState(containerId, RiskLevel.SAFE, null, Instant.EPOCH);
    }

    public RiskState transitionTo(RiskTransition transition) {
        return new RiskState(
                containerId,
                transition.to(),
                transition.predictionId(),
                transition.occurredAt()
        );
    }
}

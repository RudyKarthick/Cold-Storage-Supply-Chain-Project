package com.cco.risk.domain.model;

import java.time.Instant;
import java.util.UUID;

public record RiskTransition(
        String transitionId,
        String containerId,
        RiskLevel from,
        RiskLevel to,
        TransitionReason reason,
        Instant occurredAt,
        String predictionId
) {
    public static RiskTransition of(String containerId,
                                    RiskLevel from,
                                    RiskLevel to,
                                    TransitionReason reason,
                                    Instant occurredAt,
                                    String predictionId) {
        return new RiskTransition(
                UUID.randomUUID().toString(),
                containerId,
                from,
                to,
                reason,
                occurredAt == null ? Instant.now() : occurredAt,
                predictionId
        );
    }
}

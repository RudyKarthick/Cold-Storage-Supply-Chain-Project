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
        String predictionId,
        DecisionExplanation explanation
) {
    public static RiskTransition of(String containerId,
                                    RiskLevel from,
                                    RiskLevel to,
                                    TransitionReason reason,
                                    Instant occurredAt,
                                    String predictionId) {
        return of(containerId, from, to, reason, occurredAt, predictionId, null);
    }

    public static RiskTransition of(String containerId,
                                    RiskLevel from,
                                    RiskLevel to,
                                    TransitionReason reason,
                                    Instant occurredAt,
                                    String predictionId,
                                    DecisionExplanation explanation) {
        return new RiskTransition(
                UUID.randomUUID().toString(),
                containerId,
                from,
                to,
                reason,
                occurredAt == null ? Instant.now() : occurredAt,
                predictionId,
                explanation
        );
    }
}

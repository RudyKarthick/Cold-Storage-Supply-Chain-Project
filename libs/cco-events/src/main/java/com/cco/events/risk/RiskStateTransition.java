package com.cco.events.risk;

import com.cco.events.common.RiskLevel;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RiskStateTransition(
        String transitionId,
        String containerId,
        RiskLevel from,
        RiskLevel to,
        TransitionReason reason,
        Instant occurredAt,
        String predictionId
) {
    public enum TransitionReason {
        RUL_BREACH,
        UNCERTAINTY_BREACH,
        TELEMETRY_LOST,
        RECOVERY,
        MANUAL
    }
}

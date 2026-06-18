package com.cco.agent.domain.model;

import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;

import java.time.Instant;

public record RiskSignal(
        String transitionId,
        String containerId,
        RiskLevel from,
        RiskLevel to,
        String reason,
        Instant occurredAt,
        String predictionId
) {
    public static RiskSignal from(RiskStateTransition event) {
        return new RiskSignal(
                event.transitionId(),
                event.containerId(),
                event.from(),
                event.to(),
                event.reason() == null ? null : event.reason().name(),
                event.occurredAt(),
                event.predictionId()
        );
    }

    public String asUntrustedText() {
        return "transitionId=" + transitionId
                + ", containerId=" + containerId
                + ", from=" + from
                + ", to=" + to
                + ", reason=" + reason
                + ", occurredAt=" + occurredAt
                + ", predictionId=" + predictionId;
    }
}

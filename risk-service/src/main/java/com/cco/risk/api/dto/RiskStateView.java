package com.cco.risk.api.dto;

import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;

import java.time.Instant;

public record RiskStateView(
        String containerId,
        RiskLevel level,
        String lastPredictionId,
        Instant updatedAt
) {
    public static RiskStateView from(RiskState state) {
        return new RiskStateView(
                state.containerId(),
                state.level(),
                state.lastPredictionId(),
                state.updatedAt()
        );
    }
}

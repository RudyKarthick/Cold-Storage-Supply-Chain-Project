package com.cco.agent.support.fixtures;

import com.cco.agent.domain.model.RiskSignal;
import com.cco.events.common.RiskLevel;

import java.time.Instant;

public final class AgentFixtures {

    private AgentFixtures() {
    }

    public static RiskSignal criticalRiskSignal() {
        return criticalRiskSignal("container-1");
    }

    public static RiskSignal criticalRiskSignal(String containerId) {
        return new RiskSignal(
                "transition-" + containerId,
                containerId,
                RiskLevel.WARNING,
                RiskLevel.CRITICAL,
                "RUL_BREACH",
                Instant.parse("2026-06-13T00:00:00Z"),
                "prediction-1"
        );
    }

    public static RiskSignal warningRiskSignal(String containerId) {
        return new RiskSignal(
                "transition-" + containerId,
                containerId,
                RiskLevel.SAFE,
                RiskLevel.WARNING,
                "RUL_BREACH",
                Instant.parse("2026-06-13T00:00:00Z"),
                "prediction-1"
        );
    }
}

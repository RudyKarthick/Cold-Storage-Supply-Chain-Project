package com.cco.agent.domain.decisionintelligence;

import java.util.Objects;

public record RiskStateSummary(
        RiskSeverity severity,
        String reason
) {
    public RiskStateSummary {
        Objects.requireNonNull(severity, "severity is required");
        reason = reason == null || reason.isBlank() ? "No risk reason provided." : reason;
    }
}

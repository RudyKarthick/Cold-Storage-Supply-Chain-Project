package com.cco.agent.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record AgentDecision(
        String decisionId,
        String containerId,
        DecisionOutcome outcome,
        DecisionSource source,
        String reason,
        double confidence,
        Optional<ProposedAction> proposedAction,
        List<GuardrailOutcome> guardrails,
        Instant decidedAt
) {
    public enum DecisionOutcome {
        PROPOSE,
        SUPPRESS,
        DEFER_TO_HUMAN
    }
}

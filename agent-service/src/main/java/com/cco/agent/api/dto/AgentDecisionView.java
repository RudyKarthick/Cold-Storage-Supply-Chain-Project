package com.cco.agent.api.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record AgentDecisionView(
        String decisionId,
        String containerId,
        String outcome,
        String source,
        Double confidence,
        String reason,
        String actionType,
        boolean humanApprovalRequired,
        JsonNode proposedAction,
        JsonNode guardrails,
        Instant decidedAt
) {
}

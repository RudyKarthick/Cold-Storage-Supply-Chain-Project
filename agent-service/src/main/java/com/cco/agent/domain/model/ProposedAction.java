package com.cco.agent.domain.model;

import com.cco.events.tms.AgentActionProposed;

import java.time.Instant;
import java.util.Map;

public record ProposedAction(
        String actionId,
        String idempotencyKey,
        String containerId,
        String carrierId,
        String actionType,
        Integer currentPriority,
        Integer requestedPriority,
        String destination,
        String reason,
        Instant proposedAt,
        Map<String, Object> metadata
) {
    public AgentActionProposed toEvent() {
        return new AgentActionProposed(
                actionId,
                idempotencyKey,
                containerId,
                carrierId,
                actionType,
                currentPriority,
                requestedPriority,
                destination,
                reason,
                proposedAt,
                metadata
        );
    }
}

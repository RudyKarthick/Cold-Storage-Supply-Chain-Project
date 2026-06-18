package com.cco.tms.domain.model;

import com.cco.events.tms.AgentActionProposed;

import java.time.Instant;
import java.util.Map;

public record ProposedAction(
        String actionId,
        String idempotencyKey,
        String containerId,
        String carrierId,
        String rawActionType,
        Integer currentPriority,
        Integer requestedPriority,
        String destination,
        String reason,
        Instant proposedAt,
        Map<String, Object> metadata
) {
    public static ProposedAction from(AgentActionProposed event) {
        return new ProposedAction(
                event.actionId(),
                event.idempotencyKey(),
                event.containerId(),
                event.carrierId(),
                event.actionType(),
                event.currentPriority(),
                event.requestedPriority(),
                event.destination(),
                event.reason(),
                event.proposedAt(),
                event.metadata() == null ? Map.of() : Map.copyOf(event.metadata())
        );
    }
}

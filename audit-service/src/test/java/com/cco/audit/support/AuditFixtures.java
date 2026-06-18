package com.cco.audit.support;

import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;
import com.cco.events.tms.TmsActionExecuted;

import java.time.Instant;
import java.util.Map;

public final class AuditFixtures {

    private AuditFixtures() {
    }

    public static RiskStateTransition risk(String id, String containerId, Instant occurredAt) {
        return new RiskStateTransition(
                id,
                containerId,
                RiskLevel.WARNING,
                RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH,
                occurredAt,
                "prediction-" + id
        );
    }

    public static Map<String, Object> decision(String id, String containerId, Instant decidedAt) {
        return Map.of(
                "decisionId", id,
                "containerId", containerId,
                "outcome", "PROPOSE",
                "source", "RULES",
                "reason", "critical risk",
                "confidence", 0.91,
                "decidedAt", decidedAt.toString()
        );
    }

    public static TmsActionExecuted action(String id, String containerId, Instant occurredAt) {
        return new TmsActionExecuted(
                id,
                "idem-" + id,
                containerId,
                "carrier-1",
                "EXPEDITE",
                TmsActionExecuted.Status.EXECUTED,
                "executed by carrier TMS",
                occurredAt,
                "tms-" + id,
                Map.of("requestedPriority", 1)
        );
    }

    public static Map<String, Object> notification(String id, String containerId, Instant createdAt) {
        return Map.of(
                "notificationId", id,
                "sourceEventId", "source-" + id,
                "containerId", containerId,
                "carrierId", "carrier-1",
                "action", "EMAIL",
                "message", "Container critical",
                "createdAt", createdAt.toString()
        );
    }
}

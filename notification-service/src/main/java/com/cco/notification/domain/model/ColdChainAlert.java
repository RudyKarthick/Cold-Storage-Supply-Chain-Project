package com.cco.notification.domain.model;

import com.cco.events.common.RiskLevel;

import java.time.Instant;
import java.util.Objects;

public record ColdChainAlert(
        String alertId,
        String sourceEventId,
        String containerId,
        RiskLevel severity,
        AlertLifecycle lifecycle,
        String reason,
        Instant createdAt,
        Instant acknowledgedAt,
        Instant snoozedUntil,
        String snoozeReason
) {
    public ColdChainAlert {
        Objects.requireNonNull(alertId, "alertId is required");
        Objects.requireNonNull(sourceEventId, "sourceEventId is required");
        Objects.requireNonNull(containerId, "containerId is required");
        Objects.requireNonNull(severity, "severity is required");
        Objects.requireNonNull(lifecycle, "lifecycle is required");
        Objects.requireNonNull(reason, "reason is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public ColdChainAlert acknowledge(Instant acknowledgedAt) {
        return new ColdChainAlert(alertId, sourceEventId, containerId, severity,
                AlertLifecycle.ACKNOWLEDGED, reason, createdAt, acknowledgedAt, snoozedUntil, snoozeReason);
    }

    public ColdChainAlert snooze(Instant snoozedUntil, String snoozeReason) {
        return new ColdChainAlert(alertId, sourceEventId, containerId, severity,
                AlertLifecycle.SNOOZED, reason, createdAt, acknowledgedAt, snoozedUntil, snoozeReason);
    }

    public ColdChainAlert resolve(Instant resolvedAt) {
        return new ColdChainAlert(alertId, sourceEventId, containerId, severity,
                AlertLifecycle.RESOLVED, reason, createdAt, acknowledgedAt == null ? resolvedAt : acknowledgedAt,
                snoozedUntil, snoozeReason);
    }
}

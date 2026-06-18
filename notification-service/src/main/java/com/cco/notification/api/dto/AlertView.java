package com.cco.notification.api.dto;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.domain.model.ColdChainAlert;

import java.time.Instant;

public record AlertView(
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
    public static AlertView from(ColdChainAlert alert) {
        return new AlertView(
                alert.alertId(),
                alert.sourceEventId(),
                alert.containerId(),
                alert.severity(),
                alert.lifecycle(),
                alert.reason(),
                alert.createdAt(),
                alert.acknowledgedAt(),
                alert.snoozedUntil(),
                alert.snoozeReason()
        );
    }
}

package com.cco.notification.domain.service;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.ColdChainAlert;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class AlertLifecycleService {

    public ColdChainAlert acknowledge(ColdChainAlert alert, Instant acknowledgedAt) {
        return alert.acknowledge(acknowledgedAt);
    }

    public ColdChainAlert snooze(ColdChainAlert alert, String reason, Duration duration, Instant now) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Snooze reason is required");
        }
        return alert.snooze(now.plus(duration), reason.trim());
    }

    public ColdChainAlert autoResolveIfAllowed(ColdChainAlert alert, Instant resolvedAt) {
        if (alert.severity() == RiskLevel.CRITICAL) {
            return alert;
        }
        return alert.resolve(resolvedAt);
    }
}

package com.cco.notification.support;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.domain.model.ColdChainAlert;

import java.time.Instant;
import java.util.Map;

public final class NotificationFixtures {

    public static final Instant NOW = Instant.parse("2026-06-13T10:15:30Z");

    private NotificationFixtures() {
    }

    public static RiskStateTransition transition(String transitionId,
                                                 String containerId,
                                                 RiskLevel from,
                                                 RiskLevel to) {
        return new RiskStateTransition(
                transitionId,
                containerId,
                from,
                to,
                RiskStateTransition.TransitionReason.RUL_BREACH,
                NOW,
                "prediction-" + transitionId
        );
    }

    public static DeviceAlert telemetryLost(String alertId, String containerId) {
        return new DeviceAlert(
                alertId,
                "device-" + containerId,
                containerId,
                DeviceAlert.AlertType.TELEMETRY_LOST,
                NOW,
                Map.of("source", "test"),
                "telemetry lost"
        );
    }

    public static ColdChainAlert openAlert(String alertId, String containerId, RiskLevel severity) {
        return new ColdChainAlert(
                alertId,
                "source-" + alertId,
                containerId,
                severity,
                AlertLifecycle.OPEN,
                "test alert",
                NOW,
                null,
                null,
                null
        );
    }
}

package com.cco.risk.domain.service;

import com.cco.risk.domain.model.DeviceAlert;
import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RiskTransition;
import com.cco.risk.domain.model.TransitionReason;

import java.util.Optional;

public class TelemetryLostHandler {

    public Optional<RiskTransition> handle(RiskState currentState, DeviceAlert alert) {
        if (!"TELEMETRY_LOST".equals(alert.alertType()) || currentState.level() == RiskLevel.CRITICAL) {
            return Optional.empty();
        }
        return Optional.of(RiskTransition.of(
                currentState.containerId(),
                currentState.level(),
                RiskLevel.CRITICAL,
                TransitionReason.TELEMETRY_LOST,
                alert.occurredAt(),
                alert.alertId()
        ));
    }
}

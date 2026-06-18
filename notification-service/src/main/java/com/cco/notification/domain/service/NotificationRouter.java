package com.cco.notification.domain.service;

import com.cco.events.common.RiskLevel;
import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.NotificationDecision;
import com.cco.notification.messaging.in.TmsActionExecuted;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class NotificationRouter {

    public NotificationDecision routeRiskTransition(RiskStateTransition transition, boolean duplicate) {
        if (duplicate || transition.from() == transition.to()) {
            return NotificationDecision.none();
        }
        if (transition.to() == RiskLevel.CRITICAL) {
            ColdChainAlert alert = coldChainAlert(
                    transition.transitionId(),
                    transition.containerId(),
                    RiskLevel.CRITICAL,
                    "Critical cold-chain risk: " + transition.reason(),
                    transition.occurredAt()
            );
            CarrierNotification notification = new CarrierNotification(
                    "carrier-" + transition.transitionId(),
                    transition.transitionId(),
                    transition.containerId(),
                    "unknown",
                    "EXPEDITE_REQUIRED",
                    "Container " + transition.containerId() + " is critical. Expedite delivery.",
                    transition.occurredAt()
            );
            return new NotificationDecision(List.of(alert), List.of(notification));
        }
        if (transition.to() == RiskLevel.WARNING) {
            return new NotificationDecision(List.of(coldChainAlert(
                    transition.transitionId(),
                    transition.containerId(),
                    RiskLevel.WARNING,
                    "Warning cold-chain risk: " + transition.reason(),
                    transition.occurredAt()
            )), List.of());
        }
        return NotificationDecision.none();
    }

    public NotificationDecision routeDeviceAlert(DeviceAlert alert, boolean duplicate) {
        if (duplicate || alert.type() != DeviceAlert.AlertType.TELEMETRY_LOST) {
            return NotificationDecision.none();
        }
        return new NotificationDecision(List.of(coldChainAlert(
                alert.alertId(),
                alert.containerId(),
                RiskLevel.CRITICAL,
                "Telemetry lost for device " + alert.deviceId(),
                alert.detectedAt()
        )), List.of());
    }

    public NotificationDecision routeTmsAction(TmsActionExecuted action, boolean duplicate) {
        if (duplicate || !"EXECUTED".equalsIgnoreCase(action.status())) {
            return NotificationDecision.none();
        }
        CarrierNotification notification = new CarrierNotification(
                "carrier-action-" + action.actionId(),
                action.actionId(),
                action.containerId(),
                action.carrierId(),
                action.action(),
                "TMS action executed for container " + action.containerId() + ": " + action.action(),
                action.occurredAt() == null ? Instant.now() : action.occurredAt()
        );
        return new NotificationDecision(List.of(), List.of(notification));
    }

    private ColdChainAlert coldChainAlert(String sourceEventId,
                                          String containerId,
                                          RiskLevel severity,
                                          String reason,
                                          Instant createdAt) {
        return new ColdChainAlert(
                "alert-" + sourceEventId,
                sourceEventId,
                containerId,
                severity,
                AlertLifecycle.OPEN,
                reason,
                createdAt == null ? Instant.now() : createdAt,
                null,
                null,
                null
        );
    }

    public NotificationDecision duplicateDecision() {
        return NotificationDecision.none();
    }

    public String fallbackSourceId() {
        return UUID.randomUUID().toString();
    }
}

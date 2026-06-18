package com.cco.notification.domain.model;

import java.util.List;

public record NotificationDecision(
        List<ColdChainAlert> coldChainAlerts,
        List<CarrierNotification> carrierNotifications
) {
    public NotificationDecision {
        coldChainAlerts = List.copyOf(coldChainAlerts);
        carrierNotifications = List.copyOf(carrierNotifications);
    }

    public static NotificationDecision none() {
        return new NotificationDecision(List.of(), List.of());
    }

    public boolean isEmpty() {
        return coldChainAlerts.isEmpty() && carrierNotifications.isEmpty();
    }
}

package com.cco.notification.domain.model;

import java.time.Instant;
import java.util.Objects;

public record CarrierNotification(
        String notificationId,
        String sourceEventId,
        String containerId,
        String carrierId,
        String action,
        String message,
        Instant createdAt
) {
    public CarrierNotification {
        Objects.requireNonNull(notificationId, "notificationId is required");
        Objects.requireNonNull(sourceEventId, "sourceEventId is required");
        Objects.requireNonNull(containerId, "containerId is required");
        Objects.requireNonNull(action, "action is required");
        Objects.requireNonNull(message, "message is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }
}

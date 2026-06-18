package com.cco.notification.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record DeliveryReceipt(
        String receiptId,
        String notificationId,
        NotificationChannel channel,
        boolean delivered,
        Instant deliveredAt,
        String message
) {
    public DeliveryReceipt {
        Objects.requireNonNull(receiptId, "receiptId is required");
        Objects.requireNonNull(notificationId, "notificationId is required");
        Objects.requireNonNull(channel, "channel is required");
        Objects.requireNonNull(deliveredAt, "deliveredAt is required");
    }

    public static DeliveryReceipt delivered(String notificationId, NotificationChannel channel, String message) {
        return new DeliveryReceipt(UUID.randomUUID().toString(), notificationId, channel, true, Instant.now(), message);
    }

    public static DeliveryReceipt failed(String notificationId, NotificationChannel channel, String message) {
        return new DeliveryReceipt(UUID.randomUUID().toString(), notificationId, channel, false, Instant.now(), message);
    }
}

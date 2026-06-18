package com.cco.notification.persistence.postgres;

import com.cco.notification.domain.model.NotificationChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "delivery_receipts")
public class DeliveryReceiptEntity {

    @Id
    @Column(name = "receipt_id")
    private String receiptId;

    @Column(name = "notification_id", nullable = false)
    private String notificationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    @Column(nullable = false)
    private boolean delivered;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt;

    private String message;

    protected DeliveryReceiptEntity() {
    }

    public DeliveryReceiptEntity(String receiptId,
                                 String notificationId,
                                 NotificationChannel channel,
                                 boolean delivered,
                                 Instant deliveredAt,
                                 String message) {
        this.receiptId = receiptId;
        this.notificationId = notificationId;
        this.channel = channel;
        this.delivered = delivered;
        this.deliveredAt = deliveredAt;
        this.message = message;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public String getMessage() {
        return message;
    }
}

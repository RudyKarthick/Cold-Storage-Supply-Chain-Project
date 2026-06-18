package com.cco.tms.persistence.postgres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "webhook_events")
public class WebhookEventEntity {

    @Id
    @Column(name = "webhook_id", nullable = false)
    private String webhookId;

    @Column(name = "container_id", nullable = false)
    private String containerId;

    @Column(name = "carrier_id")
    private String carrierId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "payload", nullable = false)
    private String payload;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected WebhookEventEntity() {
    }

    public WebhookEventEntity(String webhookId,
                              String containerId,
                              String carrierId,
                              String eventType,
                              String payload,
                              Instant receivedAt) {
        this.webhookId = webhookId;
        this.containerId = containerId;
        this.carrierId = carrierId;
        this.eventType = eventType;
        this.payload = payload;
        this.receivedAt = receivedAt;
    }

    public String getWebhookId() {
        return webhookId;
    }

    public String getContainerId() {
        return containerId;
    }

    public String getCarrierId() {
        return carrierId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}

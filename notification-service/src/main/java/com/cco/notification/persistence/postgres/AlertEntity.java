package com.cco.notification.persistence.postgres;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.AlertLifecycle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "alerts")
public class AlertEntity {

    @Id
    @Column(name = "alert_id")
    private String alertId;

    @Column(name = "source_event_id", nullable = false)
    private String sourceEventId;

    @Column(name = "container_id", nullable = false)
    private String containerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertLifecycle lifecycle;

    @Column(nullable = false)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "snoozed_until")
    private Instant snoozedUntil;

    @Column(name = "snooze_reason")
    private String snoozeReason;

    protected AlertEntity() {
    }

    public AlertEntity(String alertId,
                       String sourceEventId,
                       String containerId,
                       RiskLevel severity,
                       AlertLifecycle lifecycle,
                       String reason,
                       Instant createdAt,
                       Instant acknowledgedAt,
                       Instant snoozedUntil,
                       String snoozeReason) {
        this.alertId = alertId;
        this.sourceEventId = sourceEventId;
        this.containerId = containerId;
        this.severity = severity;
        this.lifecycle = lifecycle;
        this.reason = reason;
        this.createdAt = createdAt;
        this.acknowledgedAt = acknowledgedAt;
        this.snoozedUntil = snoozedUntil;
        this.snoozeReason = snoozeReason;
    }

    public String getAlertId() {
        return alertId;
    }

    public String getSourceEventId() {
        return sourceEventId;
    }

    public String getContainerId() {
        return containerId;
    }

    public RiskLevel getSeverity() {
        return severity;
    }

    public AlertLifecycle getLifecycle() {
        return lifecycle;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public Instant getSnoozedUntil() {
        return snoozedUntil;
    }

    public String getSnoozeReason() {
        return snoozeReason;
    }
}

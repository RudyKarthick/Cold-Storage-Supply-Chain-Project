package com.cco.tms.persistence.postgres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "action_ledger")
public class ActionLedgerEntity {

    @Id
    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    @Column(name = "action_id", nullable = false)
    private String actionId;

    @Column(name = "container_id", nullable = false)
    private String containerId;

    @Column(name = "carrier_id")
    private String carrierId;

    @Column(name = "action_type", nullable = false)
    private String actionType;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "reason")
    private String reason;

    @Column(name = "tms_reference")
    private String tmsReference;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ActionLedgerEntity() {
    }

    public ActionLedgerEntity(String idempotencyKey,
                              String actionId,
                              String containerId,
                              String carrierId,
                              String actionType,
                              String status,
                              String reason,
                              String tmsReference,
                              Instant occurredAt) {
        this.idempotencyKey = idempotencyKey;
        this.actionId = actionId;
        this.containerId = containerId;
        this.carrierId = carrierId;
        this.actionType = actionType;
        this.status = status;
        this.reason = reason;
        this.tmsReference = tmsReference;
        this.occurredAt = occurredAt;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getActionId() {
        return actionId;
    }

    public String getContainerId() {
        return containerId;
    }

    public String getCarrierId() {
        return carrierId;
    }

    public String getActionType() {
        return actionType;
    }

    public String getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public String getTmsReference() {
        return tmsReference;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

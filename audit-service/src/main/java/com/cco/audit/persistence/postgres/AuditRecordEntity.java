package com.cco.audit.persistence.postgres;

import com.cco.audit.domain.model.AuditEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_records")
public class AuditRecordEntity {

    @Id
    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private AuditEventType eventType;

    @Column(name = "container_id")
    private String containerId;

    @Column(name = "batch_id")
    private String batchId;

    @Column(name = "event_timestamp", nullable = false)
    private Instant eventTimestamp;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "previous_hash", nullable = false)
    private String previousHash;

    @Column(name = "record_hash", nullable = false, unique = true)
    private String recordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuditRecordEntity() {
    }

    public AuditRecordEntity(Long sequenceNumber,
                             String eventId,
                             AuditEventType eventType,
                             String containerId,
                             String batchId,
                             Instant eventTimestamp,
                             String payloadJson,
                             String previousHash,
                             String recordHash,
                             Instant createdAt) {
        this.sequenceNumber = sequenceNumber;
        this.eventId = eventId;
        this.eventType = eventType;
        this.containerId = containerId;
        this.batchId = batchId;
        this.eventTimestamp = eventTimestamp;
        this.payloadJson = payloadJson;
        this.previousHash = previousHash;
        this.recordHash = recordHash;
        this.createdAt = createdAt;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getEventId() {
        return eventId;
    }

    public AuditEventType getEventType() {
        return eventType;
    }

    public String getContainerId() {
        return containerId;
    }

    public String getBatchId() {
        return batchId;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public String getPreviousHash() {
        return previousHash;
    }

    public String getRecordHash() {
        return recordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

package com.cco.ingestion.persistence.timescale;

import com.cco.ingestion.domain.model.ProcessingStatus;
import com.cco.ingestion.domain.model.QuarantineReason;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "raw_telemetry_archive")
public class RawTelemetryArchiveEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(nullable = false)
    private Instant receivedAt;

    private String deviceId;
    private String containerId;
    private String correlationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProcessingStatus status;

    @Enumerated(EnumType.STRING)
    private QuarantineReason quarantineReason;

    protected RawTelemetryArchiveEntity() {}

    public RawTelemetryArchiveEntity(String rawPayload,
                                     Instant receivedAt,
                                     String deviceId,
                                     String containerId,
                                     String correlationId,
                                     ProcessingStatus status,
                                     QuarantineReason quarantineReason) {
        this.rawPayload = rawPayload;
        this.receivedAt = receivedAt;
        this.deviceId = deviceId;
        this.containerId = containerId;
        this.correlationId = correlationId;
        this.status = status;
        this.quarantineReason = quarantineReason;
    }

    public Long getId() { return id; }
    public String getRawPayload() { return rawPayload; }
    public Instant getReceivedAt() { return receivedAt; }
    public String getDeviceId() { return deviceId; }
    public String getContainerId() { return containerId; }
    public String getCorrelationId() { return correlationId; }
    public ProcessingStatus getStatus() { return status; }
    public QuarantineReason getQuarantineReason() { return quarantineReason; }

    public void mark(ProcessingStatus status, QuarantineReason quarantineReason) {
        this.status = status;
        this.quarantineReason = quarantineReason;
    }
}

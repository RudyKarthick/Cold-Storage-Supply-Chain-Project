package com.cco.ingestion.persistence.timescale;

import com.cco.ingestion.domain.model.ProcessingStatus;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.RawTelemetryArchive;
import com.cco.ingestion.domain.port.RawTelemetryArchivePort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TimescaleRawTelemetryArchive implements RawTelemetryArchivePort {

    private final RawTelemetryArchiveRepository repository;

    public TimescaleRawTelemetryArchive(RawTelemetryArchiveRepository repository) {
        this.repository = repository;
    }

    @Override
    public RawTelemetryArchive create(RawTelemetryArchive archive) {
        var saved = repository.save(new RawTelemetryArchiveEntity(
                archive.rawPayload(),
                archive.receivedAt(),
                archive.deviceId(),
                archive.containerId(),
                archive.correlationId(),
                archive.status(),
                archive.quarantineReason()
        ));
        return toDomain(saved);
    }

    @Override
    @Transactional
    public void updateStatus(long archiveId, ProcessingStatus status, QuarantineReason quarantineReason) {
        var entity = repository.findById(archiveId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown raw archive id: " + archiveId));
        entity.mark(status, quarantineReason);
    }

    private RawTelemetryArchive toDomain(RawTelemetryArchiveEntity entity) {
        return new RawTelemetryArchive(
                entity.getId(),
                entity.getRawPayload(),
                entity.getReceivedAt(),
                entity.getDeviceId(),
                entity.getContainerId(),
                entity.getCorrelationId(),
                entity.getStatus(),
                entity.getQuarantineReason()
        );
    }
}

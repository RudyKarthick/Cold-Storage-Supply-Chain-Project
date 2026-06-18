package com.cco.ingestion.persistence.timescale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RawTelemetryArchiveRepository extends JpaRepository<RawTelemetryArchiveEntity, Long> {

    List<RawTelemetryArchiveEntity> findByCorrelationId(String correlationId);

    List<RawTelemetryArchiveEntity> findByDeviceId(String deviceId);
}

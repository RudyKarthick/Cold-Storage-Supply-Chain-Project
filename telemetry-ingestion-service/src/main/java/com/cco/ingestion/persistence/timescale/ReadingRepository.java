package com.cco.ingestion.persistence.timescale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ReadingRepository extends JpaRepository<ReadingEntity, Long> {

    List<ReadingEntity> findByContainerIdAndDeviceTimestampBetween(
            String containerId, Instant from, Instant to);

    List<ReadingEntity> findByDeviceId(String deviceId);
}

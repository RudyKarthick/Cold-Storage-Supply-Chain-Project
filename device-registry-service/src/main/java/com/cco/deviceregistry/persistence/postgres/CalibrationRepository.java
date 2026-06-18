package com.cco.deviceregistry.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CalibrationRepository extends JpaRepository<CalibrationEntity, String> {

    List<CalibrationEntity> findByDeviceId(String deviceId);

    // TODO DR-CAL-01: add calibration-history ordering and validity queries.
}

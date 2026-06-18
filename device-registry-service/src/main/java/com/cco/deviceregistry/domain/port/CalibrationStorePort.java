package com.cco.deviceregistry.domain.port;

import com.cco.deviceregistry.domain.model.CalibrationRecord;

import java.util.List;

public interface CalibrationStorePort {

    List<CalibrationRecord> findCalibrationByDeviceId(String deviceId);

    void save(CalibrationRecord record);

    // TODO DR-CAL-01, REG-AUD-01: implement calibration audit-history access.
}

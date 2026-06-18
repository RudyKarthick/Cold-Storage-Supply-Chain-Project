package com.cco.deviceregistry.persistence.postgres;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "calibration_records")
public class CalibrationEntity {

    @Id
    private String calibrationId;
    private String deviceId;
    private Instant calibratedAt;
    private String sensorType;
    private String result;
    private String technician;

    protected CalibrationEntity() {
    }

    public CalibrationEntity(String calibrationId,
                             String deviceId,
                             Instant calibratedAt,
                             String sensorType,
                             String result,
                             String technician) {
        this.calibrationId = calibrationId;
        this.deviceId = deviceId;
        this.calibratedAt = calibratedAt;
        this.sensorType = sensorType;
        this.result = result;
        this.technician = technician;
    }

    public String getCalibrationId() { return calibrationId; }
    public String getDeviceId() { return deviceId; }
    public Instant getCalibratedAt() { return calibratedAt; }
    public String getSensorType() { return sensorType; }
    public String getResult() { return result; }
    public String getTechnician() { return technician; }

    // TODO DR-CAL-01, REG-AUD-01: capture calibration provenance and audit metadata.
}

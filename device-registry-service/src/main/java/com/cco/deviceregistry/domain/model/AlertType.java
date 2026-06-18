package com.cco.deviceregistry.domain.model;

public enum AlertType {
    TELEMETRY_LOST,
    LOW_BATTERY,
    FROZEN_SENSOR
    // TODO EC-SEN-01, EC-SEN-07, EC-SEN-02: align alert values with device.alerts contract.
}

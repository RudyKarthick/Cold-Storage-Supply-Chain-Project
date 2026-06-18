package com.cco.deviceregistry.domain.model;

public enum DeviceLiveness {
    LIVE,
    TELEMETRY_LOST
    // TODO EC-SEN-01, FR-UI-06: keep telemetry lost visually distinct from nominal device state.
}

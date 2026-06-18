package com.cco.ingestion.domain.model;

public enum QuarantineReason {
    BAD_SCHEMA,
    IMPOSSIBLE_VALUE,
    TELEPORTING_GPS,
    NEGATIVE_KELVIN,
    HUMIDITY_OUT_OF_RANGE,
    UNIT_FLIP_DETECTED,
    SENSOR_FROZEN,
    DUPLICATE
}

package com.cco.ingestion.domain.model;

public record TelemetryState(
        Long lastSequenceNumber,
        SensorSnapshot lastSnapshot
) {}

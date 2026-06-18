package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.TelemetryState;

import java.util.Optional;

public interface TelemetryStatePort {

    Optional<TelemetryState> findByDeviceAndContainer(String deviceId, String containerId);

    void save(String deviceId, String containerId, TelemetryState state);
}

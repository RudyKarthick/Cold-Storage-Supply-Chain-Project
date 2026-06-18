package com.cco.deviceregistry.api.dto;

import com.cco.deviceregistry.domain.model.DeviceLiveness;

import java.time.Instant;
import java.util.List;

public record DeviceView(
        String deviceId,
        String containerId,
        String carrierId,
        Double latitude,
        Double longitude,
        DeviceLiveness liveness,
        Instant lastSeenAt,
        List<String> certificateIds,
        List<String> calibrationRecordIds
) {
    // TODO FR-ING-08, FR-UI-06: expand this API contract once query behavior is implemented.
}

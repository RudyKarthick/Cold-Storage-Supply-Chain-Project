package com.cco.deviceregistry.api.dto;

public record RegisterDeviceRequest(
        String deviceId,
        String containerId,
        String carrierId,
        Double latitude,
        Double longitude
) {
}

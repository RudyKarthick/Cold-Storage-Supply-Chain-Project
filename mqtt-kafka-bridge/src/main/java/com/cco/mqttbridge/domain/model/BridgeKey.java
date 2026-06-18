package com.cco.mqttbridge.domain.model;

public record BridgeKey(String containerId, String carrierId) {

    public BridgeKey {
        if (containerId == null || containerId.isBlank()) {
            throw new IllegalArgumentException("containerId is required");
        }
        if (carrierId == null || carrierId.isBlank()) {
            throw new IllegalArgumentException("carrierId is required");
        }
    }
}

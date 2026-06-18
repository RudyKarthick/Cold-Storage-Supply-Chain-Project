package com.cco.mqttbridge.domain.model;

import java.util.Arrays;

public final class RawMqttMessage {

    private final String deviceId;
    private final String topic;
    private final byte[] payload;
    private final int mqttMessageId;
    private final BridgeKey bridgeKey;

    public RawMqttMessage(String deviceId, String topic, byte[] payload, int mqttMessageId, BridgeKey bridgeKey) {
        if (deviceId == null || deviceId.isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
        }
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("topic is required");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload is required");
        }
        if (mqttMessageId < 0) {
            throw new IllegalArgumentException("mqttMessageId must not be negative");
        }
        if (bridgeKey == null) {
            throw new IllegalArgumentException("bridgeKey is required");
        }
        this.deviceId = deviceId;
        this.topic = topic;
        this.payload = Arrays.copyOf(payload, payload.length);
        this.mqttMessageId = mqttMessageId;
        this.bridgeKey = bridgeKey;
    }

    public String deviceId() {
        return deviceId;
    }

    public String topic() {
        return topic;
    }

    public byte[] payload() {
        return Arrays.copyOf(payload, payload.length);
    }

    public int mqttMessageId() {
        return mqttMessageId;
    }

    public BridgeKey bridgeKey() {
        return bridgeKey;
    }
}

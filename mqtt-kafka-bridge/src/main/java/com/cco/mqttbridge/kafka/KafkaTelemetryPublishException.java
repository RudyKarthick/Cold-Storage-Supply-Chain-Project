package com.cco.mqttbridge.kafka;

public class KafkaTelemetryPublishException extends RuntimeException {

    public KafkaTelemetryPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}

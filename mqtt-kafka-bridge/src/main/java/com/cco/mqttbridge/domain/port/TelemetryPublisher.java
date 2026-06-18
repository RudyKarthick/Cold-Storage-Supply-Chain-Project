package com.cco.mqttbridge.domain.port;

import com.cco.mqttbridge.domain.model.RawMqttMessage;

public interface TelemetryPublisher {

    void publish(RawMqttMessage message);
}

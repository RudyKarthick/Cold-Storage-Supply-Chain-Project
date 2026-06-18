package com.cco.mqttbridge.domain.service;

import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.port.DedupPort;
import com.cco.mqttbridge.domain.port.TelemetryPublisher;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BridgeService {

    private static final Logger log = LoggerFactory.getLogger(BridgeService.class);

    private final DedupPort dedupPort;
    private final TelemetryPublisher telemetryPublisher;
    private final Counter publishedCounter;
    private final Counter duplicateCounter;

    public BridgeService(DedupPort dedupPort, TelemetryPublisher telemetryPublisher, MeterRegistry meterRegistry) {
        this.dedupPort = dedupPort;
        this.telemetryPublisher = telemetryPublisher;
        this.publishedCounter = meterRegistry.counter("mqtt_bridge_published_total");
        this.duplicateCounter = meterRegistry.counter("mqtt_bridge_duplicate_total");
    }

    public boolean handle(RawMqttMessage message) {
        if (message.mqttMessageId() > 0 && !dedupPort.markIfNew(message)) {
            duplicateCounter.increment();
            log.info("suppressed duplicate MQTT message deviceId={} mqttMessageId={}",
                    message.deviceId(), message.mqttMessageId());
            return false;
        }

        telemetryPublisher.publish(message);
        publishedCounter.increment();
        log.info("published MQTT telemetry to Kafka deviceId={} containerId={} carrierId={} mqttMessageId={}",
                message.deviceId(),
                message.bridgeKey().containerId(),
                message.bridgeKey().carrierId(),
                message.mqttMessageId());
        return true;
    }
}

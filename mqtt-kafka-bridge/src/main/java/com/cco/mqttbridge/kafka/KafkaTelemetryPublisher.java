package com.cco.mqttbridge.kafka;

import com.cco.mqttbridge.config.BridgeProperties;
import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.port.TelemetryPublisher;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Component
public class KafkaTelemetryPublisher implements TelemetryPublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final BridgeProperties properties;

    public KafkaTelemetryPublisher(KafkaTemplate<String, byte[]> kafkaTemplate, BridgeProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(RawMqttMessage message) {
        ProducerRecord<String, byte[]> record = new ProducerRecord<>(
                properties.getRawTopic(),
                message.bridgeKey().containerId(),
                message.payload()
        );
        addHeader(record, "carrierId", message.bridgeKey().carrierId());
        addHeader(record, "containerId", message.bridgeKey().containerId());
        addHeader(record, "deviceId", message.deviceId());
        addHeader(record, "mqttTopic", message.topic());
        addHeader(record, "mqttMessageId", Integer.toString(message.mqttMessageId()));

        try {
            kafkaTemplate.send(record).get(properties.getKafkaSendTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            throw new KafkaTelemetryPublishException(
                    "Failed to publish raw MQTT telemetry to Kafka topic " + properties.getRawTopic(), ex);
        }
    }

    private void addHeader(ProducerRecord<String, byte[]> record, String name, String value) {
        record.headers().add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
    }
}

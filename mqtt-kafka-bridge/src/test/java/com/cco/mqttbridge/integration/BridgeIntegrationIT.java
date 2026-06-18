package com.cco.mqttbridge.integration;

import com.cco.mqttbridge.domain.model.BridgeKey;
import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.port.DedupPort;
import com.cco.mqttbridge.domain.port.TelemetryPublisher;
import com.cco.mqttbridge.domain.service.BridgeService;
import com.cco.mqttbridge.mqtt.TopicParser;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BridgeIntegrationIT {

    @Test
    void mqttTelemetryIsRepublishedToRawKafkaTopicShape() {
        TopicParser parser = new TopicParser();
        InMemoryDedup dedup = new InMemoryDedup();
        CapturingKafkaPublisher publisher = new CapturingKafkaPublisher();
        BridgeService service = new BridgeService(dedup, publisher, new SimpleMeterRegistry());

        BridgeKey key = parser.parse("reefer/carrier-a/container-a/telemetry");
        RawMqttMessage message = new RawMqttMessage(
                key.containerId(),
                "reefer/carrier-a/container-a/telemetry",
                "{\"sequence_number\":1}".getBytes(StandardCharsets.UTF_8),
                77,
                key
        );

        boolean published = service.handle(message);

        assertThat(published).isTrue();
        assertThat(publisher.records()).singleElement().satisfies(record -> {
            assertThat(record.topic()).isEqualTo("reefer.telemetry.raw");
            assertThat(record.key()).isEqualTo("container-a");
            assertThat(record.carrierId()).isEqualTo("carrier-a");
            assertThat(record.containerId()).isEqualTo("container-a");
            assertThat(record.mqttMessageId()).isEqualTo(77);
            assertThat(new String(record.payload(), StandardCharsets.UTF_8)).isEqualTo("{\"sequence_number\":1}");
        });
    }

    @Test
    void qosOneDuplicateMqttMessageIdOnlyProducesOneKafkaRecord() {
        TopicParser parser = new TopicParser();
        InMemoryDedup dedup = new InMemoryDedup();
        CapturingKafkaPublisher publisher = new CapturingKafkaPublisher();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        BridgeService service = new BridgeService(dedup, publisher, meterRegistry);

        BridgeKey key = parser.parse("reefer/carrier-a/container-a/telemetry");
        RawMqttMessage firstDelivery = new RawMqttMessage(
                key.containerId(),
                "reefer/carrier-a/container-a/telemetry",
                "first".getBytes(StandardCharsets.UTF_8),
                77,
                key
        );
        RawMqttMessage redelivery = new RawMqttMessage(
                key.containerId(),
                "reefer/carrier-a/container-a/telemetry",
                "redelivery".getBytes(StandardCharsets.UTF_8),
                77,
                key
        );

        assertThat(service.handle(firstDelivery)).isTrue();
        assertThat(service.handle(redelivery)).isFalse();

        assertThat(publisher.records()).hasSize(1);
        assertThat(new String(publisher.records().getFirst().payload(), StandardCharsets.UTF_8)).isEqualTo("first");
        assertThat(meterRegistry.counter("mqtt_bridge_duplicate_total").count()).isEqualTo(1.0);
    }

    private static final class InMemoryDedup implements DedupPort {
        private final Set<String> seen = new HashSet<>();

        @Override
        public boolean markIfNew(RawMqttMessage message) {
            return seen.add(message.deviceId() + ":" + message.mqttMessageId());
        }
    }

    private static final class CapturingKafkaPublisher implements TelemetryPublisher {
        private final List<CapturedKafkaRecord> records = new ArrayList<>();

        @Override
        public void publish(RawMqttMessage message) {
            records.add(new CapturedKafkaRecord(
                    "reefer.telemetry.raw",
                    message.bridgeKey().containerId(),
                    message.bridgeKey().containerId(),
                    message.bridgeKey().carrierId(),
                    message.mqttMessageId(),
                    message.payload()
            ));
        }

        List<CapturedKafkaRecord> records() {
            return records;
        }
    }

    private record CapturedKafkaRecord(
            String topic,
            String key,
            String containerId,
            String carrierId,
            int mqttMessageId,
            byte[] payload
    ) {
    }
}

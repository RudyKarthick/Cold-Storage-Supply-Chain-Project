package com.cco.mqttbridge.domain;

import com.cco.mqttbridge.domain.model.BridgeKey;
import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.port.DedupPort;
import com.cco.mqttbridge.domain.port.TelemetryPublisher;
import com.cco.mqttbridge.domain.service.BridgeService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BridgeServiceTest {

    @Test
    void uniqueMessagePublishesRawPayload() {
        InMemoryDedup dedup = new InMemoryDedup();
        CapturingPublisher publisher = new CapturingPublisher();
        BridgeService service = new BridgeService(dedup, publisher, new SimpleMeterRegistry());
        RawMqttMessage message = message(10, "{\"temp\":2.4}");

        boolean published = service.handle(message);

        assertThat(published).isTrue();
        assertThat(publisher.messages()).singleElement().satisfies(record -> {
            assertThat(record.deviceId()).isEqualTo("container-42");
            assertThat(record.bridgeKey().carrierId()).isEqualTo("carrier-7");
            assertThat(record.bridgeKey().containerId()).isEqualTo("container-42");
            assertThat(new String(record.payload(), StandardCharsets.UTF_8)).isEqualTo("{\"temp\":2.4}");
        });
    }

    @Test
    void duplicateMqttMessageIdDoesNotPublishAgain() {
        InMemoryDedup dedup = new InMemoryDedup();
        CapturingPublisher publisher = new CapturingPublisher();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        BridgeService service = new BridgeService(dedup, publisher, meterRegistry);

        boolean first = service.handle(message(10, "first"));
        boolean duplicate = service.handle(message(10, "duplicate-redelivery"));

        assertThat(first).isTrue();
        assertThat(duplicate).isFalse();
        assertThat(publisher.messages()).hasSize(1);
        assertThat(new String(publisher.messages().getFirst().payload(), StandardCharsets.UTF_8)).isEqualTo("first");
        assertThat(meterRegistry.counter("mqtt_bridge_published_total").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("mqtt_bridge_duplicate_total").count()).isEqualTo(1.0);
    }

    @Test
    void qosZeroMessageIdDoesNotPoisonDedupWindow() {
        InMemoryDedup dedup = new InMemoryDedup();
        CapturingPublisher publisher = new CapturingPublisher();
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        BridgeService service = new BridgeService(dedup, publisher, meterRegistry);

        boolean first = service.handle(message(0, "first-qos0"));
        boolean second = service.handle(message(0, "second-qos0"));

        assertThat(first).isTrue();
        assertThat(second).isTrue();
        assertThat(publisher.messages()).hasSize(2);
        assertThat(publisher.messages())
                .extracting(record -> new String(record.payload(), StandardCharsets.UTF_8))
                .containsExactly("first-qos0", "second-qos0");
        assertThat(dedup.seen).isEmpty();
        assertThat(meterRegistry.counter("mqtt_bridge_published_total").count()).isEqualTo(2.0);
        assertThat(meterRegistry.counter("mqtt_bridge_duplicate_total").count()).isZero();
    }

    private RawMqttMessage message(int mqttMessageId, String payload) {
        BridgeKey key = new BridgeKey("container-42", "carrier-7");
        return new RawMqttMessage(
                "container-42",
                "reefer/carrier-7/container-42/telemetry",
                payload.getBytes(StandardCharsets.UTF_8),
                mqttMessageId,
                key
        );
    }

    private static final class InMemoryDedup implements DedupPort {
        private final Set<String> seen = new HashSet<>();

        @Override
        public boolean markIfNew(RawMqttMessage message) {
            return seen.add(message.deviceId() + ":" + message.mqttMessageId());
        }
    }

    private static final class CapturingPublisher implements TelemetryPublisher {
        private final List<RawMqttMessage> messages = new ArrayList<>();

        @Override
        public void publish(RawMqttMessage message) {
            messages.add(message);
        }

        List<RawMqttMessage> messages() {
            return messages;
        }
    }
}

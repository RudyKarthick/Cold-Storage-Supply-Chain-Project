package com.cco.mqttbridge.domain;

import com.cco.mqttbridge.domain.model.BridgeKey;
import com.cco.mqttbridge.mqtt.TopicParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicParserTest {

    private final TopicParser parser = new TopicParser();

    @Test
    void parsesCarrierAndContainerFromTelemetryTopic() {
        BridgeKey key = parser.parse("reefer/carrier-7/container-42/telemetry");

        assertThat(key.carrierId()).isEqualTo("carrier-7");
        assertThat(key.containerId()).isEqualTo("container-42");
    }

    @Test
    void rejectsUnexpectedTopicShape() {
        assertThatThrownBy(() -> parser.parse("reefer/carrier-7/container-42/status"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reefer/{carrier}/{container}/telemetry");
    }

    @Test
    void rejectsBlankCarrierOrContainer() {
        assertThatThrownBy(() -> parser.parse("reefer//container-42/telemetry"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse("reefer/carrier-7//telemetry"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

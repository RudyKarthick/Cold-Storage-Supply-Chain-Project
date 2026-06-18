package com.cco.mqttbridge.mqtt;

import com.cco.mqttbridge.domain.model.BridgeKey;
import org.springframework.stereotype.Component;

@Component
public class TopicParser {

    public BridgeKey parse(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("MQTT topic is required");
        }

        String[] segments = topic.split("/", -1);
        if (segments.length != 4
                || !"reefer".equals(segments[0])
                || !"telemetry".equals(segments[3])
                || segments[1].isBlank()
                || segments[2].isBlank()) {
            throw new IllegalArgumentException("Expected MQTT topic format reefer/{carrier}/{container}/telemetry");
        }

        return new BridgeKey(segments[2], segments[1]);
    }
}

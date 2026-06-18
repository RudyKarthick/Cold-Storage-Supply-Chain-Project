package com.cco.deviceregistry.integration;

import com.cco.deviceregistry.support.ContainersConfig;
import com.cco.deviceregistry.support.DeviceFixtures;
import com.cco.deviceregistry.support.KafkaTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class TelemetryLostIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @Value("${cco.kafka.topics.validated}") String validatedTopic;
    @Value("${cco.kafka.topics.alerts}") String alertsTopic;

    @Test
    void silenceProducesTelemetryLostAlert() throws Exception {
        String deviceId = "it-lost-" + UUID.randomUUID();

        try (var alertConsumer = kafka.stringConsumer()) {
            waitForKafkaListeners();
            kafka.send(validatedTopic, deviceId, DeviceFixtures.telemetry(
                    deviceId, "container-lost", "2026-06-11T10:00:00Z", 4.0, 80.0, 3.7));

            var alert = kafka.pollValueContaining(alertConsumer, alertsTopic, deviceId, Duration.ofSeconds(20));

            assertThat(alert).isPresent();
            assertThat(alert.get()).contains("TELEMETRY_LOST");
        }
    }

    private void waitForKafkaListeners() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("validatedTelemetryConsumer"), 1);
    }
}

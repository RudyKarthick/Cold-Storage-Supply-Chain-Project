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
class LowBatteryAlertIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @Value("${cco.kafka.topics.validated}") String validatedTopic;
    @Value("${cco.kafka.topics.alerts}") String alertsTopic;

    @Test
    void lowBatteryTelemetryProducesDeviceAlert() throws Exception {
        String deviceId = "it-low-battery-" + UUID.randomUUID();

        try (var alertConsumer = kafka.stringConsumer()) {
            waitForKafkaListeners();
            kafka.send(validatedTopic, deviceId, DeviceFixtures.telemetry(
                    deviceId, "container-low", "2026-06-11T10:00:00Z", 4.0, 80.0, 3.1));

            var alerts = kafka.pollValuesContainingForFullDuration(
                    alertConsumer, alertsTopic, deviceId, Duration.ofSeconds(20));

            assertThat(alerts).anySatisfy(alert -> assertThat(alert).contains("LOW_BATTERY"));
        }
    }

    private void waitForKafkaListeners() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("validatedTelemetryConsumer"), 1);
    }
}

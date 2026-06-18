package com.cco.deviceregistry.integration;

import com.cco.deviceregistry.domain.port.DeviceShadowPort;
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
class ShadowUpdateIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired DeviceShadowPort deviceShadowPort;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @Value("${cco.kafka.topics.validated}") String validatedTopic;

    @Test
    void validatedTelemetryUpdatesDeviceShadow() throws Exception {
        String deviceId = "it-shadow-" + UUID.randomUUID();

        waitForKafkaListeners();
        kafka.send(validatedTopic, deviceId, DeviceFixtures.telemetry(
                deviceId, "container-shadow", "2026-06-11T10:00:00Z", 4.2, 81.0, 3.8));

        var shadow = awaitShadow(deviceId);

        assertThat(shadow).isPresent();
        assertThat(shadow.get().containerId()).isEqualTo("container-shadow");
        assertThat(shadow.get().temperatureCelsius()).isEqualTo(4.2);
        assertThat(shadow.get().relativeHumidity()).isEqualTo(81.0);
    }

    private java.util.Optional<com.cco.deviceregistry.domain.model.DeviceShadow> awaitShadow(String deviceId)
            throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            var shadow = deviceShadowPort.findByDeviceId(deviceId);
            if (shadow.isPresent()) {
                return shadow;
            }
            Thread.sleep(250);
        }
        return java.util.Optional.empty();
    }

    private void waitForKafkaListeners() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("validatedTelemetryConsumer"), 1);
    }
}

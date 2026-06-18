package com.cco.risk.integration;

import com.cco.risk.integration.support.ContainersConfig;
import com.cco.risk.integration.support.KafkaTestSupport;
import com.cco.risk.integration.support.RiskFixtures;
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
@Testcontainers
class RiskPipelineIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @Value("${cco.kafka.topics.rul-predictions}") String predictionsTopic;
    @Value("${cco.kafka.topics.device-alerts}") String alertsTopic;
    @Value("${cco.kafka.topics.risk-state}") String riskStateTopic;

    @Test
    void consecutiveRulPredictionsBelowThresholdProduceCriticalTransition() throws Exception {
        String containerId = "risk-critical-" + UUID.randomUUID();

        try (var consumer = kafka.stringConsumer()) {
            waitForKafkaListeners();
            for (int i = 0; i < 3; i++) {
                kafka.send(predictionsTopic, containerId,
                        RiskFixtures.prediction("critical-" + containerId + "-" + i, containerId, 2.0));
            }

            var events = kafka.pollValuesContainingForFullDuration(
                    consumer, riskStateTopic, containerId, Duration.ofSeconds(12));

            assertThat(events).hasSize(1);
            assertThat(events.getFirst()).contains("\"to\":\"CRITICAL\"");
        }
    }

    @Test
    void duplicatePredictionIdProducesOnlyOneTransitionEvent() throws Exception {
        String containerId = "risk-duplicate-" + UUID.randomUUID();
        var duplicate = RiskFixtures.prediction("duplicate-prediction-" + containerId, containerId, 2.0);

        try (var consumer = kafka.stringConsumer()) {
            waitForKafkaListeners();
            kafka.send(predictionsTopic, containerId, duplicate);
            kafka.send(predictionsTopic, containerId, duplicate);
            kafka.send(predictionsTopic, containerId,
                    RiskFixtures.prediction("duplicate-fill-1-" + containerId, containerId, 2.0));
            kafka.send(predictionsTopic, containerId,
                    RiskFixtures.prediction("duplicate-fill-2-" + containerId, containerId, 2.0));

            var events = kafka.pollValuesContainingForFullDuration(
                    consumer, riskStateTopic, containerId, Duration.ofSeconds(12));

            assertThat(events).hasSize(1);
            assertThat(events.getFirst()).contains("\"to\":\"CRITICAL\"");
        }
    }

    @Test
    void telemetryLostAlertProducesImmediateCriticalTransition() throws Exception {
        String containerId = "risk-lost-" + UUID.randomUUID();

        try (var consumer = kafka.stringConsumer()) {
            waitForKafkaListeners();
            kafka.send(alertsTopic, containerId, RiskFixtures.telemetryLost("lost-" + containerId, containerId));

            var events = kafka.pollValuesContainingForFullDuration(
                    consumer, riskStateTopic, containerId, Duration.ofSeconds(12));

            assertThat(events).hasSize(1);
            assertThat(events.getFirst()).contains("\"to\":\"CRITICAL\"");
            assertThat(events.getFirst()).contains("\"reason\":\"TELEMETRY_LOST\"");
        }
    }

    private void waitForKafkaListeners() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("rulPredictionConsumer"), 1);
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("deviceAlertConsumer"), 1);
    }
}

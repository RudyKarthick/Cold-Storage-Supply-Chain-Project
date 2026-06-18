package com.cco.notification.integration;

import com.cco.events.common.RiskLevel;
import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.persistence.postgres.AlertRepository;
import com.cco.notification.persistence.postgres.DeliveryReceiptRepository;
import com.cco.notification.support.ContainersConfig;
import com.cco.notification.support.KafkaTestSupport;
import com.cco.notification.support.NotificationFixtures;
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
class NotificationPipelineIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
    @Autowired AlertRepository alertRepository;
    @Autowired DeliveryReceiptRepository receiptRepository;

    @Value("${cco.kafka.topics.risk-state}") String riskStateTopic;
    @Value("${cco.kafka.topics.notifications-outbound}") String outboundTopic;

    @Test
    void criticalRiskTransitionPersistsOpenAlertPublishesOutboundAndDeduplicates() throws Exception {
        String containerId = "notify-critical-" + UUID.randomUUID();
        String transitionId = "transition-" + containerId;
        var transition = NotificationFixtures.transition(transitionId, containerId, RiskLevel.SAFE, RiskLevel.CRITICAL);

        try (var consumer = kafka.stringConsumer()) {
            waitForRiskStateListener();

            kafka.send(riskStateTopic, containerId, transition);
            var firstEvents = kafka.pollValuesContainingForFullDuration(
                    consumer, outboundTopic, containerId, Duration.ofSeconds(8));

            assertThat(firstEvents).hasSize(2);
            assertThat(firstEvents).anySatisfy(value -> assertThat(value).contains("\"alertId\":\"alert-" + transitionId + "\""));
            assertThat(firstEvents).anySatisfy(value -> assertThat(value).contains("\"notificationId\":\"carrier-" + transitionId + "\""));

            var alert = alertRepository.findById("alert-" + transitionId).orElseThrow();
            assertThat(alert.getLifecycle()).isEqualTo(AlertLifecycle.OPEN);
            assertThat(alert.getContainerId()).isEqualTo(containerId);
            assertThat(receiptRepository.findAll()).hasSize(2);

            kafka.send(riskStateTopic, containerId, transition);
            var duplicateEvents = kafka.pollValuesContainingForFullDuration(
                    consumer, outboundTopic, containerId, Duration.ofSeconds(4));

            assertThat(duplicateEvents).isEmpty();
            assertThat(alertRepository.findAll()).hasSize(1);
        }
    }

    private void waitForRiskStateListener() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("riskStateConsumer"), 1);
    }
}

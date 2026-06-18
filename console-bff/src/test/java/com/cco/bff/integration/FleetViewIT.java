package com.cco.bff.integration;

import com.cco.bff.support.ContainersConfig;
import com.cco.bff.support.KafkaTestSupport;
import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "cco.bff.kafka.enabled=true"
)
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers
class FleetViewIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired TestRestTemplate restTemplate;
    @Autowired KafkaListenerEndpointRegistry registry;

    @Value("${cco.bff.topics.risk-state}") String riskTopic;

    @Test
    void publishedRiskTransitionAppearsInFleetView() throws Exception {
        String containerId = "bff-cont-" + UUID.randomUUID();
        waitForRiskProjector();

        kafka.send(riskTopic, containerId, new RiskStateTransition(
                "transition-" + containerId,
                containerId,
                RiskLevel.SAFE,
                RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH,
                Instant.parse("2026-06-10T12:00:00Z"),
                "prediction-" + containerId
        ));

        String response = waitForFleetContaining(containerId);

        assertThat(response).contains(containerId);
        assertThat(response).contains("\"riskLevel\":\"CRITICAL\"");
        assertThat(response).contains("\"telemetryLost\":false");
    }

    private void waitForRiskProjector() {
        ContainerTestUtils.waitForAssignment(registry.getListenerContainer("bffRiskStateProjector"), 1);
    }

    private String waitForFleetContaining(String containerId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        String body = "";
        while (System.nanoTime() < deadline) {
            body = restTemplate.getForObject("/api/bff/fleet", String.class);
            if (body != null && body.contains(containerId)) {
                return body;
            }
            Thread.sleep(200);
        }
        return body;
    }
}

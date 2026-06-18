package com.cco.audit.integration;

import com.cco.audit.api.dto.ChainStatus;
import com.cco.audit.api.dto.LineageView;
import com.cco.audit.persistence.postgres.AuditRecordRepository;
import com.cco.audit.support.AuditFixtures;
import com.cco.audit.support.ContainersConfig;
import com.cco.audit.support.KafkaTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers
class AuditChainIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired AuditRecordRepository repository;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired TestRestTemplate restTemplate;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @Value("${cco.audit.topics.risk-state}") String riskTopic;
    @Value("${cco.audit.topics.decision-log}") String decisionTopic;
    @Value("${cco.audit.topics.tms-actions-executed}") String actionTopic;
    @Value("${cco.audit.topics.notifications-outbound}") String notificationTopic;

    @Test
    void kafkaEventsAppendOnceLineageQueriesAndTamperBreaksChainAtExactSequence() throws Exception {
        waitForKafkaListeners();
        String containerId = "audit-cont-" + UUID.randomUUID();
        Instant base = Instant.parse("2026-06-10T12:00:00Z");

        kafka.send(riskTopic, containerId, AuditFixtures.risk("risk-" + containerId, containerId, base));
        kafka.send(riskTopic, containerId, AuditFixtures.risk("risk-" + containerId, containerId, base));
        kafka.send(decisionTopic, containerId, AuditFixtures.decision("decision-" + containerId, containerId, base.plusSeconds(1)));
        kafka.send(actionTopic, containerId, AuditFixtures.action("action-" + containerId, containerId, base.plusSeconds(2)));
        kafka.send(notificationTopic, containerId, AuditFixtures.notification("notification-" + containerId, containerId, base.plusSeconds(3)));

        waitForCount(4);

        List<Long> sequences = repository.findAllByOrderBySequenceNumberAsc().stream()
                .map(entity -> entity.getSequenceNumber())
                .toList();
        assertThat(sequences).isSorted();
        assertThat(repository.findAllByOrderBySequenceNumberAsc())
                .extracting("eventId")
                .containsExactlyInAnyOrder(
                        "risk-" + containerId,
                        "decision-" + containerId,
                        "action-" + containerId,
                        "notification-" + containerId
                );

        ChainStatus intact = restTemplate.getForObject("/audit/verify", ChainStatus.class);
        assertThat(intact).isNotNull();
        assertThat(intact.intact()).isTrue();
        assertThat(intact.firstBrokenSequence()).isNull();

        LineageView lineage = restTemplate.getForObject(
                "/audit/lineage?containerId={containerId}&from={from}&to={to}",
                LineageView.class,
                containerId,
                base.minusSeconds(1).toString(),
                base.plusSeconds(10).toString()
        );
        assertThat(lineage).isNotNull();
        assertThat(lineage.records()).hasSize(4);
        assertThat(lineage.records())
                .extracting(LineageView.Entry::eventType)
                .extracting(Enum::name)
                .containsExactlyInAnyOrder("RISK_STATE", "AGENT_DECISION", "TMS_ACTION", "NOTIFICATION");
        assertThat(lineage.records()).extracting(LineageView.Entry::sequenceNumber).isSorted();

        long secondSequence = repository.findAllByOrderBySequenceNumberAsc().stream()
                .map(entity -> entity.getSequenceNumber())
                .sorted()
                .skip(1)
                .findFirst()
                .orElseThrow();
        jdbcTemplate.update(
                "update audit_records set payload_json = ? where sequence_number = ?",
                "{\"tampered\":true}",
                secondSequence
        );

        ChainStatus broken = restTemplate.getForObject("/audit/verify", ChainStatus.class);
        assertThat(broken).isNotNull();
        assertThat(broken.intact()).isFalse();
        assertThat(broken.firstBrokenSequence()).isEqualTo(secondSequence);
    }

    private void waitForKafkaListeners() {
        waitFor("auditRiskStateConsumer");
        waitFor("auditDecisionLogConsumer");
        waitFor("auditActionExecutedConsumer");
        waitFor("auditNotificationConsumer");
    }

    private void waitFor(String listenerId) {
        ContainerTestUtils.waitForAssignment(kafkaListenerEndpointRegistry.getListenerContainer(listenerId), 1);
    }

    private void waitForCount(long expected) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            if (repository.count() == expected) {
                return;
            }
            Thread.sleep(200);
        }
        assertThat(repository.count()).isEqualTo(expected);
    }

}

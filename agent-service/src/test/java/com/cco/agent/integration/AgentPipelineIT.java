package com.cco.agent.integration;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.GroundingPort;
import com.cco.agent.domain.port.KillSwitchPort;
import com.cco.agent.domain.port.ReasoningPort;
import com.cco.agent.support.ContainersConfig;
import com.cco.agent.support.KafkaTestSupport;
import com.cco.events.common.RiskLevel;
import com.cco.events.risk.RiskStateTransition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import({ContainersConfig.class, AgentPipelineIT.Fakes.class})
@Testcontainers
class AgentPipelineIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
    @Autowired KillSwitchPort killSwitchPort;

    @Value("${cco.agent.topics.risk-state}") String riskStateTopic;
    @Value("${cco.agent.topics.action-proposed}") String actionProposedTopic;
    @Value("${cco.agent.topics.decision-log}") String decisionLogTopic;

    @Test
    void criticalNonPharmaRiskProducesExpediteProposalAndDecisionLog() throws Exception {
        String containerId = "agent-perishable-" + UUID.randomUUID();
        killSwitchPort.setEnabled(true);

        try (var actionConsumer = kafka.stringConsumer(); var decisionConsumer = kafka.stringConsumer()) {
            waitForKafkaListener();
            kafka.send(riskStateTopic, containerId, transition(containerId));

            var actions = kafka.pollValuesContainingForFullDuration(
                    actionConsumer, actionProposedTopic, containerId, Duration.ofSeconds(10));
            var decisions = kafka.pollValuesContainingForFullDuration(
                    decisionConsumer, decisionLogTopic, containerId, Duration.ofSeconds(10));

            assertThat(actions).hasSize(1);
            assertThat(actions.getFirst()).contains("\"actionType\":\"EXPEDITE\"");
            assertThat(decisions).hasSize(1);
            assertThat(decisions.getFirst()).contains("\"outcome\":\"PROPOSE\"");
        }
    }

    @Test
    void criticalPharmaRiskDefersToHumanAndPublishesNoProposal() throws Exception {
        String containerId = "agent-pharma-" + UUID.randomUUID();
        killSwitchPort.setEnabled(true);

        try (var actionConsumer = kafka.stringConsumer(); var decisionConsumer = kafka.stringConsumer()) {
            waitForKafkaListener();
            kafka.send(riskStateTopic, containerId, transition(containerId));

            var actions = kafka.pollValuesContainingForFullDuration(
                    actionConsumer, actionProposedTopic, containerId, Duration.ofSeconds(5));
            var decisions = kafka.pollValuesContainingForFullDuration(
                    decisionConsumer, decisionLogTopic, containerId, Duration.ofSeconds(10));

            assertThat(actions).isEmpty();
            assertThat(decisions).hasSize(1);
            assertThat(decisions.getFirst()).contains("\"outcome\":\"DEFER_TO_HUMAN\"");
            assertThat(decisions.getFirst()).contains("HUMAN_APPROVAL_REQUIRED_PHARMA");
        }
    }

    @Test
    void killSwitchOffSuppressesRegardlessOfInput() throws Exception {
        String containerId = "agent-disabled-" + UUID.randomUUID();
        killSwitchPort.setEnabled(false);

        try (var actionConsumer = kafka.stringConsumer(); var decisionConsumer = kafka.stringConsumer()) {
            waitForKafkaListener();
            kafka.send(riskStateTopic, containerId, transition(containerId));

            var actions = kafka.pollValuesContainingForFullDuration(
                    actionConsumer, actionProposedTopic, containerId, Duration.ofSeconds(5));
            var decisions = kafka.pollValuesContainingForFullDuration(
                    decisionConsumer, decisionLogTopic, containerId, Duration.ofSeconds(10));

            assertThat(actions).isEmpty();
            assertThat(decisions).hasSize(1);
            assertThat(decisions.getFirst()).contains("\"outcome\":\"SUPPRESS\"");
            assertThat(decisions.getFirst()).contains("KILL_SWITCH_OFF");
        }
    }

    private void waitForKafkaListener() {
        ContainerTestUtils.waitForAssignment(
                kafkaListenerEndpointRegistry.getListenerContainer("agentRiskStateConsumer"), 1);
    }

    private RiskStateTransition transition(String containerId) {
        return new RiskStateTransition(
                "transition-" + containerId,
                containerId,
                RiskLevel.WARNING,
                RiskLevel.CRITICAL,
                RiskStateTransition.TransitionReason.RUL_BREACH,
                Instant.now(),
                "prediction-" + containerId
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Fakes {
        @Bean
        @Primary
        ReasoningPort fakeReasoning() {
            return (riskSignal, groundingContext) ->
                    new ReasoningPort.ReasoningResult(true, 0.95, "expedite critical RUL breach", "EXPEDITE");
        }

        @Bean
        @Primary
        GroundingPort fakeGrounding() {
            return (RiskSignal signal) -> {
                String text = signal.containerId().contains("pharma")
                        ? "insulin vaccine pharma shipment"
                        : "salmon perishable shipment";
                return new GroundingContext(List.of(new GroundingContext.GroundingChunk(text, "fixture", 1.0)));
            };
        }
    }
}

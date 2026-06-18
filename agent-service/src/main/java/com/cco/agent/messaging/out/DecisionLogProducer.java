package com.cco.agent.messaging.out;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.port.DecisionLogPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class DecisionLogProducer implements DecisionLogPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final AgentProperties properties;

    public DecisionLogProducer(KafkaTemplate<String, Object> kafkaTemplate, AgentProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(AgentDecision decision) {
        try {
            kafkaTemplate.send(properties.getTopics().getDecisionLog(), decision.containerId(), decision)
                    .get(properties.getKafkaSendTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to publish agent decision log " + decision.decisionId(), ex);
        }
    }
}

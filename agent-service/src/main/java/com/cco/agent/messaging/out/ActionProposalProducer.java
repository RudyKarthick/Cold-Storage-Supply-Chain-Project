package com.cco.agent.messaging.out;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.ProposedAction;
import com.cco.agent.domain.port.ActionProposalPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class ActionProposalProducer implements ActionProposalPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final AgentProperties properties;

    public ActionProposalProducer(KafkaTemplate<String, Object> kafkaTemplate, AgentProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(ProposedAction proposedAction) {
        try {
            kafkaTemplate.send(properties.getTopics().getActionProposed(), proposedAction.containerId(), proposedAction.toEvent())
                    .get(properties.getKafkaSendTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to publish agent action proposal " + proposedAction.actionId(), ex);
        }
    }
}

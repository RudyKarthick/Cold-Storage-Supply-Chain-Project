package com.cco.agent.messaging.in;

import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.service.AgentDecisionService;
import com.cco.events.risk.RiskStateTransition;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RiskStateConsumer {

    private final AgentDecisionService decisionService;

    public RiskStateConsumer(AgentDecisionService decisionService) {
        this.decisionService = decisionService;
    }

    @KafkaListener(
            id = "agentRiskStateConsumer",
            topics = "${cco.agent.topics.risk-state}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "riskStateKafkaListenerContainerFactory"
    )
    public void consume(RiskStateTransition event) {
        decisionService.decide(RiskSignal.from(event));
    }
}

package com.cco.tms.messaging.in;

import com.cco.events.tms.AgentActionProposed;
import com.cco.tms.domain.service.ActionExecutionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AgentActionConsumer {

    private final ActionExecutionService actionExecutionService;

    public AgentActionConsumer(ActionExecutionService actionExecutionService) {
        this.actionExecutionService = actionExecutionService;
    }

    @KafkaListener(
            topics = "${cco.kafka.topics.agent-actions-proposed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "agentActionKafkaListenerContainerFactory"
    )
    public void consume(AgentActionProposed event) {
        actionExecutionService.process(event);
    }
}

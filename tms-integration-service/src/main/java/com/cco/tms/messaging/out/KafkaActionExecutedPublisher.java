package com.cco.tms.messaging.out;

import com.cco.tms.config.TmsProperties;
import com.cco.tms.domain.model.ActionOutcome;
import com.cco.tms.domain.port.ActionExecutedPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class KafkaActionExecutedPublisher implements ActionExecutedPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TmsProperties properties;

    public KafkaActionExecutedPublisher(KafkaTemplate<String, Object> kafkaTemplate, TmsProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(ActionOutcome outcome) {
        try {
            kafkaTemplate.send(properties.getKafka().getTopics().getTmsActionsExecuted(),
                            outcome.containerId(),
                            outcome.toEvent())
                    .get(properties.getKafka().getPublishTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to publish TMS action outcome " + outcome.idempotencyKey(), ex);
        }
    }
}

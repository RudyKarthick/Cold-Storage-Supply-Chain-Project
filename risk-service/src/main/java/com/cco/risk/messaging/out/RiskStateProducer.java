package com.cco.risk.messaging.out;

import com.cco.risk.domain.model.RiskTransition;
import com.cco.risk.domain.port.RiskTransitionPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class RiskStateProducer implements RiskTransitionPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;
    private final Duration publishTimeout;

    public RiskStateProducer(KafkaTemplate<String, Object> kafkaTemplate,
                             @Value("${cco.kafka.topics.risk-state}") String topic,
                             @Value("${cco.kafka.publish-timeout:5s}") Duration publishTimeout) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.publishTimeout = publishTimeout;
    }

    @Override
    public void publish(RiskTransition transition) {
        try {
            kafkaTemplate.send(topic, transition.containerId(), transition)
                    .get(publishTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Interrupted while publishing risk transition for " + transition.containerId(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException(
                    "Failed to publish risk transition for " + transition.containerId(), e);
        }
    }
}

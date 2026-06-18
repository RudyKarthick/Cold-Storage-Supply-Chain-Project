package com.cco.tms.messaging.out;

import com.cco.tms.config.TmsProperties;
import com.cco.tms.domain.model.TmsWebhookEvent;
import com.cco.tms.domain.port.WebhookPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class KafkaWebhookPublisher implements WebhookPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TmsProperties properties;

    public KafkaWebhookPublisher(KafkaTemplate<String, Object> kafkaTemplate, TmsProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(TmsWebhookEvent event) {
        try {
            kafkaTemplate.send(properties.getKafka().getTopics().getTmsWebhooksInbound(), event.containerId(), event)
                    .get(properties.getKafka().getPublishTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to publish TMS webhook " + event.webhookId(), ex);
        }
    }
}

package com.cco.notification.messaging.out;

import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.port.NotificationPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class NotificationProducer implements NotificationPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;
    private final Duration publishTimeout;

    public NotificationProducer(KafkaTemplate<String, Object> kafkaTemplate,
                                @Value("${cco.kafka.topics.notifications-outbound}") String topic,
                                @Value("${cco.kafka.publish-timeout:5s}") Duration publishTimeout) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.publishTimeout = publishTimeout;
    }

    @Override
    public void publishColdChainAlert(ColdChainAlert alert) {
        publish(alert.containerId(), alert);
    }

    @Override
    public void publishCarrierNotification(CarrierNotification notification) {
        publish(notification.containerId(), notification);
    }

    private void publish(String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload).get(publishTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing notification for " + key, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to publish notification for " + key, e);
        }
    }
}

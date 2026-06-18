package com.cco.deviceregistry.messaging.out;

import com.cco.deviceregistry.domain.model.DeviceAlert;
import com.cco.deviceregistry.domain.port.DeviceAlertPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class DeviceAlertProducer implements DeviceAlertPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;
    private final Duration publishTimeout;

    public DeviceAlertProducer(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${cco.kafka.topics.alerts}") String topic,
                               @Value("${cco.kafka.publish-timeout:5s}") Duration publishTimeout) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.publishTimeout = publishTimeout;
    }

    @Override
    public void publish(DeviceAlert alert) {
        // TODO EC-SEN-01, EC-SEN-07, EC-SEN-02, OBS-METRIC-01: publish device.alerts with idempotent keys.
        try {
            kafkaTemplate.send(topic, alert.deviceId(), alert)
                    .get(publishTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing device alert for " + alert.deviceId(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to publish device alert for " + alert.deviceId(), e);
        }
    }
}

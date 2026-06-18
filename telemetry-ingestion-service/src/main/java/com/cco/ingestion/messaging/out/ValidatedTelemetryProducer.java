package com.cco.ingestion.messaging.out;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.port.ValidatedReadingPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class ValidatedTelemetryProducer implements ValidatedReadingPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;
    private final IngestionProperties properties;

    public ValidatedTelemetryProducer(KafkaTemplate<String, Object> kafkaTemplate,
                                      @Value("${cco.kafka.topics.validated}") String topic,
                                      IngestionProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.properties = properties;
    }

    @Override
    public void publish(CanonicalReading reading) {
        try {
            kafkaTemplate.send(topic, reading.containerId(), reading)
                    .get(properties.getKafkaPublishTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing validated telemetry for device "
                    + reading.deviceId(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to publish validated telemetry for device "
                    + reading.deviceId(), e);
        }
    }
}

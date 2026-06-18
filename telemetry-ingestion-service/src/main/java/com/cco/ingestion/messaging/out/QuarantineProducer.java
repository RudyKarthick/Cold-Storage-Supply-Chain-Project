package com.cco.ingestion.messaging.out;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.port.QuarantinePublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class QuarantineProducer implements QuarantinePublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;
    private final IngestionProperties properties;

    public QuarantineProducer(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${cco.kafka.topics.quarantine}") String topic,
                               IngestionProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.properties = properties;
    }

    @Override
    public void publish(Reading original, QuarantineReason reason) {
        publishEnvelope(original, original == null ? "unreadable" : original.toString(), reason);
    }

    @Override
    public void publishRaw(Object original, QuarantineReason reason) {
        publishEnvelope(null, original == null ? "unreadable" : original.toString(), reason);
    }

    private void publishEnvelope(Reading original, String originalPayload, QuarantineReason reason) {
        var envelope = Map.of(
                "original", originalPayload,
                "reason", reason.name()
        );
        String key = original == null ? "unknown-device" : original.deviceId();
        try {
            kafkaTemplate.send(topic, key, envelope)
                    .get(properties.getKafkaPublishTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing quarantine telemetry for key " + key, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Failed to publish quarantine telemetry for key " + key, e);
        }
    }
}

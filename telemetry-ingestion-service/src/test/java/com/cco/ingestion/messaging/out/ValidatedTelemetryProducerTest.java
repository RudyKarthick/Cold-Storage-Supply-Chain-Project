package com.cco.ingestion.messaging.out;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.support.TelemetryFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ValidatedTelemetryProducerTest {

    KafkaTemplate<String, Object> kafkaTemplate;
    IngestionProperties properties;
    ValidatedTelemetryProducer producer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        kafkaTemplate = mock(KafkaTemplate.class);
        properties = new IngestionProperties();
        properties.setKafkaPublishTimeout(Duration.ofMillis(10));
        producer = new ValidatedTelemetryProducer(kafkaTemplate, "validated-topic", properties);
    }

    @Test
    void waitsForSuccessfulSendAcknowledgement() {
        var reading = TelemetryFixtures.canonicalReading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918);
        when(kafkaTemplate.send(eq("validated-topic"), eq(reading.containerId()), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.publish(reading);

        verify(kafkaTemplate).send("validated-topic", reading.containerId(), reading);
    }

    @Test
    void failedSendFutureThrowsClearException() {
        var reading = TelemetryFixtures.canonicalReading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918);
        CompletableFuture<SendResult<String, Object>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("broker rejected send"));
        when(kafkaTemplate.send(eq("validated-topic"), eq(reading.containerId()), any()))
                .thenReturn(failed);

        assertThatThrownBy(() -> producer.publish(reading))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish validated telemetry")
                .hasRootCauseMessage("broker rejected send");
    }

    @Test
    void neverCompletingSendFutureTimesOut() {
        var reading = TelemetryFixtures.canonicalReading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918);
        when(kafkaTemplate.send(eq("validated-topic"), eq(reading.containerId()), any()))
                .thenReturn(new CompletableFuture<>());

        assertThatThrownBy(() -> producer.publish(reading))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish validated telemetry");
    }
}

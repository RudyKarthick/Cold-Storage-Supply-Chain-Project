package com.cco.ingestion.messaging.out;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.support.TelemetryFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuarantineProducerTest {

    KafkaTemplate<String, Object> kafkaTemplate;
    IngestionProperties properties;
    QuarantineProducer producer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        kafkaTemplate = mock(KafkaTemplate.class);
        properties = new IngestionProperties();
        properties.setKafkaPublishTimeout(Duration.ofMillis(10));
        producer = new QuarantineProducer(kafkaTemplate, "quarantine-topic", properties);
    }

    @Test
    void waitsForSuccessfulSendAcknowledgement() {
        var reading = TelemetryFixtures.validReading();
        when(kafkaTemplate.send(eq("quarantine-topic"), eq(reading.deviceId()), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.publish(reading, QuarantineReason.DUPLICATE);

        verify(kafkaTemplate).send(eq("quarantine-topic"), eq(reading.deviceId()), any());
    }

    @Test
    void failedSendFutureThrowsClearException() {
        var reading = TelemetryFixtures.validReading();
        CompletableFuture<SendResult<String, Object>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("broker rejected send"));
        when(kafkaTemplate.send(eq("quarantine-topic"), eq(reading.deviceId()), any()))
                .thenReturn(failed);

        assertThatThrownBy(() -> producer.publish(reading, QuarantineReason.DUPLICATE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish quarantine telemetry")
                .hasRootCauseMessage("broker rejected send");
    }

    @Test
    void neverCompletingSendFutureTimesOut() {
        var reading = TelemetryFixtures.validReading();
        when(kafkaTemplate.send(eq("quarantine-topic"), eq(reading.deviceId()), any()))
                .thenReturn(new CompletableFuture<>());

        assertThatThrownBy(() -> producer.publish(reading, QuarantineReason.DUPLICATE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish quarantine telemetry");
    }
}

package com.cco.ingestion.integration;

import com.cco.ingestion.support.ContainersConfig;
import com.cco.ingestion.persistence.timescale.RawTelemetryArchiveRepository;
import com.cco.ingestion.support.KafkaTestSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sends an EC-SEN-03 reading (negative Kelvin) and verifies it arrives on the quarantine DLQ.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class QuarantineRoutingIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired RawTelemetryArchiveRepository archiveRepository;
    @Autowired ObjectMapper objectMapper;

    @Value("${cco.kafka.topics.raw}") String rawTopic;
    @Value("${cco.kafka.topics.quarantine}") String quarantineTopic;

    @Test
    void impossibleValueRoutedToQuarantineTopicAndArchived() throws Exception {
        String deviceId = "it-invalid-" + UUID.randomUUID();
        String correlationId = "corr-" + deviceId;
        String raw = """
                {
                  "device_id": "%s",
                  "container_id": "it-container-2",
                  "sequence_number": 2001,
                  "device_timestamp": "2026-06-11T10:00:00Z",
                  "temperature": -300.0,
                  "temperature_unit": "CELSIUS",
                  "relative_humidity": 82.5,
                  "latitude": 25.7617,
                  "longitude": -80.1918,
                  "door_open": false,
                  "battery_voltage": 3.75
                }
                """.formatted(deviceId);

        try (var consumer = kafka.stringConsumer()) {
            kafka.send(rawTopic, correlationId, objectMapper.readValue(raw, java.util.Map.class));
            var quarantine = kafka.pollValueContaining(consumer, quarantineTopic, "NEGATIVE_KELVIN", Duration.ofSeconds(20));

            assertThat(quarantine).isPresent();
            assertThat(quarantine.get()).contains(deviceId);
            assertThat(archiveRepository.findByCorrelationId(correlationId))
                    .singleElement()
                    .satisfies(archive -> {
                        assertThat(archive.getStatus().name()).isEqualTo("QUARANTINED");
                        assertThat(archive.getQuarantineReason().name()).isEqualTo("NEGATIVE_KELVIN");
                    });
        }
    }
}

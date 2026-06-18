package com.cco.ingestion.integration;

import com.cco.ingestion.support.ContainersConfig;
import com.cco.ingestion.domain.model.ProcessingStatus;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.persistence.timescale.RawTelemetryArchiveRepository;
import com.cco.ingestion.persistence.timescale.ReadingRepository;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sends two identical (deviceId, sequenceNumber) readings; second must land in quarantine (FR-ING-04).
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class DedupIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired ReadingRepository readingRepository;
    @Autowired RawTelemetryArchiveRepository archiveRepository;
    @Autowired ObjectMapper objectMapper;

    @Value("${cco.kafka.topics.raw}") String rawTopic;
    @Value("${cco.kafka.topics.validated}") String validatedTopic;
    @Value("${cco.kafka.topics.quarantine}") String quarantineTopic;

    @Test
    void duplicateSequenceNumberIsQuarantinedAndNotPublishedTwice() throws Exception {
        String deviceId = "it-dedup-" + UUID.randomUUID();
        String raw = """
                {
                  "device_id": "%s",
                  "container_id": "it-container-3",
                  "sequence_number": 3001,
                  "device_timestamp": "2026-06-11T10:00:00Z",
                  "temperature": 4.2,
                  "temperature_unit": "CELSIUS",
                  "relative_humidity": 82.5,
                  "latitude": 25.7617,
                  "longitude": -80.1918,
                  "door_open": false,
                  "battery_voltage": 3.75
                }
                """.formatted(deviceId);

        try (var validatedConsumer = kafka.stringConsumer();
             var quarantineConsumer = kafka.stringConsumer()) {
            var payload = objectMapper.readValue(raw, java.util.Map.class);
            kafka.send(rawTopic, "corr-" + deviceId + "-1", payload);
            assertThat(kafka.pollValueContaining(validatedConsumer, validatedTopic, deviceId, Duration.ofSeconds(20))).isPresent();

            kafka.send(rawTopic, "corr-" + deviceId + "-2", payload);
            var quarantine = kafka.pollValueContaining(quarantineConsumer, quarantineTopic, deviceId, Duration.ofSeconds(20));

            assertThat(quarantine).isPresent();
            assertThat(quarantine.get()).contains("DUPLICATE");
            assertThat(readingRepository.findByDeviceId(deviceId)).hasSize(1);
        }
    }

    @Test
    void duplicateStormPublishesOnlyOneValidatedReading() throws Exception {
        String deviceId = "it-storm-" + UUID.randomUUID();
        String raw = """
                {
                  "device_id": "%s",
                  "container_id": "it-container-storm",
                  "sequence_number": 4001,
                  "device_timestamp": "2026-06-11T10:00:00Z",
                  "temperature": 4.2,
                  "temperature_unit": "CELSIUS",
                  "relative_humidity": 82.5,
                  "latitude": 25.7617,
                  "longitude": -80.1918,
                  "door_open": false,
                  "battery_voltage": 3.75
                }
                """.formatted(deviceId);
        var payload = objectMapper.readValue(raw, java.util.Map.class);

        try (var validatedConsumer = kafka.stringConsumer();
             var quarantineConsumer = kafka.stringConsumer()) {
            for (int i = 0; i < 12; i++) {
                kafka.send(rawTopic, "corr-" + deviceId + "-" + i, payload);
            }

            List<String> validated = kafka.pollValuesContainingForFullDuration(
                    validatedConsumer, validatedTopic, deviceId, Duration.ofSeconds(20));
            List<String> quarantined = kafka.pollValuesContainingForFullDuration(
                    quarantineConsumer, quarantineTopic, deviceId, Duration.ofSeconds(20));

            assertThat(validated).hasSize(1);
            assertThat(quarantined).hasSize(11);
            assertThat(quarantined).allSatisfy(message -> assertThat(message).contains("DUPLICATE"));
            assertThat(readingRepository.findByDeviceId(deviceId)).hasSize(1);
            assertThat(archiveRepository.findByDeviceId(deviceId))
                    .hasSize(12)
                    .satisfies(archives -> {
                        assertThat(archives)
                                .filteredOn(archive -> archive.getStatus() == ProcessingStatus.VALIDATED)
                                .hasSize(1);
                        assertThat(archives)
                                .filteredOn(archive -> archive.getStatus() == ProcessingStatus.QUARANTINED
                                        && archive.getQuarantineReason() == QuarantineReason.DUPLICATE)
                                .hasSize(11);
                    });
        }
    }
}

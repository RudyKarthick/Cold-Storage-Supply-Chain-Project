package com.cco.ingestion.integration;

import com.cco.ingestion.support.ContainersConfig;
import com.cco.ingestion.domain.port.TelemetryStatePort;
import com.cco.ingestion.support.KafkaTestSupport;
import com.cco.ingestion.persistence.timescale.RawTelemetryArchiveRepository;
import com.cco.ingestion.persistence.timescale.ReadingRepository;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 * End-to-end: raw reading on reefer.telemetry.raw → validated on reefer.telemetry.validated.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class IngestionPipelineIT {

    @Autowired KafkaTestSupport kafka;
    @Autowired ReadingRepository readingRepository;
    @Autowired RawTelemetryArchiveRepository archiveRepository;
    @Autowired TelemetryStatePort telemetryStatePort;
    @Autowired ObjectMapper objectMapper;

    @Value("${cco.kafka.topics.raw}") String rawTopic;
    @Value("${cco.kafka.topics.validated}") String validatedTopic;
    @Value("${cco.kafka.topics.quarantine}") String quarantineTopic;

    @Test
    void validReadingFlowsThroughToValidatedTopicAndPersists() throws Exception {
        String deviceId = "it-valid-" + UUID.randomUUID();
        String correlationId = "corr-" + deviceId;
        String raw = """
                {
                  "device_id": "%s",
                  "container_id": "it-container-1",
                  "sequence_number": 1001,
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

        try (var consumer = kafka.stringConsumer()) {
            kafka.send(rawTopic, correlationId, objectMapper.readValue(raw, java.util.Map.class));
            var validated = kafka.pollValueContaining(consumer, validatedTopic, deviceId, Duration.ofSeconds(20));

            assertThat(validated).isPresent();
            assertThat(readingRepository.findByDeviceId(deviceId)).hasSize(1);
            assertThat(archiveRepository.findByCorrelationId(correlationId))
                    .singleElement()
                    .satisfies(archive -> assertThat(archive.getStatus().name()).isEqualTo("VALIDATED"));
        }
    }

    @Test
    void replayBackfillBurstPersistsAndPublishesOutOfOrderValidReadings() throws Exception {
        String deviceId = "it-backfill-" + UUID.randomUUID();
        String containerId = "it-container-backfill";
        var readings = List.of(
                payload(deviceId, containerId, 100L, "2026-06-11T10:00:00Z", 4.0, 25.7617, -80.1918),
                payload(deviceId, containerId, 103L, "2026-06-11T10:03:00Z", 4.3, 25.7817, -80.1918),
                payload(deviceId, containerId, 101L, "2026-06-11T10:01:00Z", 4.1, 25.7717, -80.1918)
        );

        try (var consumer = kafka.stringConsumer();
             var quarantineConsumer = kafka.stringConsumer()) {
            for (int i = 0; i < readings.size(); i++) {
                kafka.send(rawTopic, "corr-" + deviceId + "-" + i, readings.get(i));
            }

            var validated = kafka.pollValuesContaining(consumer, validatedTopic, deviceId, 3, Duration.ofSeconds(25));
            var quarantined = kafka.pollValuesContainingForFullDuration(
                    quarantineConsumer, quarantineTopic, deviceId, Duration.ofSeconds(10));

            assertThat(validated).hasSize(3);
            assertThat(quarantined).isEmpty();
            assertThat(readingRepository.findByDeviceId(deviceId))
                    .extracting("sequenceNumber")
                    .containsExactlyInAnyOrder(100L, 101L, 103L);
            assertThat(archiveRepository.findByDeviceId(deviceId))
                    .hasSize(3)
                    .allSatisfy(archive -> assertThat(archive.getStatus().name()).isEqualTo("VALIDATED"));
            assertThat(telemetryStatePort.findByDeviceAndContainer(deviceId, containerId))
                    .get()
                    .satisfies(state -> assertThat(state.lastSequenceNumber()).isEqualTo(103L));
        }
    }

    @Test
    void liveCamelCaseBatchPublishesEveryValidReadingWithoutSilentDrops() throws Exception {
        String unique = UUID.randomUUID().toString();
        String deviceId = "it-live-device-" + unique;
        String containerId = "it-live-container-" + unique;
        int count = 20;

        try (var validatedConsumer = kafka.stringConsumer();
             var quarantineConsumer = kafka.stringConsumer()) {
            for (int i = 0; i < count; i++) {
                kafka.send(rawTopic, "corr-" + deviceId + "-" + i, livePayload(
                        deviceId,
                        containerId,
                        101L + i,
                        "2026-06-11T10:%02d:%02dZ".formatted(i / 12, (i % 12) * 5),
                        12.4 + (i * 0.4)
                ));
            }

            var validated = kafka.pollValuesContaining(
                    validatedConsumer, validatedTopic, deviceId, count, Duration.ofSeconds(40));
            var quarantined = kafka.pollValuesContainingForFullDuration(
                    quarantineConsumer, quarantineTopic, deviceId, Duration.ofSeconds(10));

            assertThat(validated).hasSize(count);
            assertThat(quarantined).isEmpty();
            assertThat(readingRepository.findByDeviceId(deviceId))
                    .hasSize(count)
                    .extracting("sequenceNumber")
                    .contains(101L, 120L);
            assertThat(archiveRepository.findByDeviceId(deviceId))
                    .hasSize(count)
                    .allSatisfy(archive -> assertThat(archive.getStatus().name()).isEqualTo("VALIDATED"));
        }
    }

    private java.util.Map<String, Object> payload(String deviceId,
                                                  String containerId,
                                                  long sequenceNumber,
                                                  String timestamp,
                                                  double temperature,
                                                  double latitude,
                                                  double longitude) {
        return java.util.Map.ofEntries(
                java.util.Map.entry("device_id", deviceId),
                java.util.Map.entry("container_id", containerId),
                java.util.Map.entry("sequence_number", sequenceNumber),
                java.util.Map.entry("device_timestamp", timestamp),
                java.util.Map.entry("temperature", temperature),
                java.util.Map.entry("temperature_unit", "CELSIUS"),
                java.util.Map.entry("relative_humidity", 82.5),
                java.util.Map.entry("latitude", latitude),
                java.util.Map.entry("longitude", longitude),
                java.util.Map.entry("door_open", false),
                java.util.Map.entry("battery_voltage", 3.75)
        );
    }

    private java.util.Map<String, Object> livePayload(String deviceId,
                                                      String containerId,
                                                      long sequenceNumber,
                                                      String timestamp,
                                                      double temperatureC) {
        return java.util.Map.ofEntries(
                java.util.Map.entry("deviceId", deviceId),
                java.util.Map.entry("containerId", containerId),
                java.util.Map.entry("sequenceNumber", sequenceNumber),
                java.util.Map.entry("deviceTimestamp", timestamp),
                java.util.Map.entry("temperatureC", temperatureC),
                java.util.Map.entry("relativeHumidity", 82.5),
                java.util.Map.entry("latitude", 25.7617),
                java.util.Map.entry("longitude", -80.1918),
                java.util.Map.entry("doorOpen", false),
                java.util.Map.entry("batteryVoltage", 3.75)
        );
    }
}

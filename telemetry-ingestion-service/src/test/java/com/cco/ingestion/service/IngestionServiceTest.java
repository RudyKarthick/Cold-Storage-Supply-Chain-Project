package com.cco.ingestion.service;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.*;
import com.cco.ingestion.domain.port.*;
import com.cco.ingestion.domain.service.IngestionService;
import com.cco.ingestion.domain.validation.*;
import com.cco.ingestion.support.TelemetryFixtures;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IngestionServiceTest {

    FakeDeduplicationPort deduplicationPort;
    CapturingDeviceShadowPort deviceShadowPort;
    CapturingReadingStorePort readingStorePort;
    CapturingValidatedPublisher validatedPublisher;
    CapturingQuarantinePublisher quarantinePublisher;
    CapturingTelemetryStatePort telemetryStatePort;
    CapturingSequenceGapReporter sequenceGapReporter;
    CapturingRawArchivePort rawArchivePort;

    IngestionService service;

    @BeforeEach
    void setUp() {
        deduplicationPort = new FakeDeduplicationPort();
        deviceShadowPort = new CapturingDeviceShadowPort();
        readingStorePort = new CapturingReadingStorePort();
        validatedPublisher = new CapturingValidatedPublisher();
        quarantinePublisher = new CapturingQuarantinePublisher();
        telemetryStatePort = new CapturingTelemetryStatePort();
        sequenceGapReporter = new CapturingSequenceGapReporter();
        rawArchivePort = new CapturingRawArchivePort();

        var properties = new IngestionProperties();
        properties.setMaxGpsSpeedKph(180.0);
        properties.setFrozenSensorWindowSeconds(60);
        var objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

        var pipeline = new ValidationPipeline(
                new SchemaValidator(),
                new UnitCanonicalizer(),
                new PhysicalPlausibilityCheck()
        );
        service = new IngestionService(pipeline, new UnitCanonicalizer(),
                deduplicationPort, deviceShadowPort,
                readingStorePort, validatedPublisher, quarantinePublisher,
                telemetryStatePort, sequenceGapReporter, rawArchivePort,
                new TelemetryAnomalyDetector(properties), objectMapper);
    }

    @Test
    void validReadingIsStoredShadowedAndPublished() {
        var reading = TelemetryFixtures.validReading();

        service.ingest(reading);

        assertThat(deduplicationPort.markedSeen).isEqualTo(new DeviceKey(reading.deviceId(), reading.sequenceNumber()));
        assertThat(readingStorePort.saved).isNotNull();
        assertThat(deviceShadowPort.updated).isSameAs(readingStorePort.saved);
        assertThat(validatedPublisher.published).isSameAs(readingStorePort.saved);
        assertThat(quarantinePublisher.reason).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.VALIDATED);
    }

    @Test
    void duplicateReadingIsQuarantined() {
        deduplicationPort.duplicate = true;
        var reading = TelemetryFixtures.validReading();

        service.ingest(reading);

        assertThat(quarantinePublisher.original).isSameAs(reading);
        assertThat(quarantinePublisher.reason).isEqualTo(QuarantineReason.DUPLICATE);
        assertThat(validatedPublisher.published).isNull();
        assertThat(readingStorePort.saved).isNull();
        assertThat(deviceShadowPort.updated).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.QUARANTINED);
        assertThat(rawArchivePort.reasonById.get(1L)).isEqualTo(QuarantineReason.DUPLICATE);
    }

    @Test
    void impossibleReadingIsQuarantinedBeforeDeduplication() {
        var reading = TelemetryFixtures.impossibleReading();

        service.ingest(reading);

        assertThat(quarantinePublisher.original).isSameAs(reading);
        assertThat(quarantinePublisher.reason).isEqualTo(QuarantineReason.NEGATIVE_KELVIN);
        assertThat(deduplicationPort.checked).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.QUARANTINED);
    }

    @Test
    void unreadableRawPayloadIsPublishedToQuarantineWithOriginalPayload() {
        Map<String, Object> badPayload = Map.of(
                "deviceId", "bad-device-1",
                "containerId", "bad-container-1",
                "temperatureC", 12.4
        );

        service.ingest(badPayload);

        assertThat(quarantinePublisher.rawOriginal).isEqualTo(badPayload);
        assertThat(quarantinePublisher.reason).isEqualTo(QuarantineReason.BAD_SCHEMA);
        assertThat(validatedPublisher.published).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.QUARANTINED);
        assertThat(rawArchivePort.reasonById.get(1L)).isEqualTo(QuarantineReason.BAD_SCHEMA);
    }

    @Test
    void sequenceGapIsReportedWithoutQuarantiningCurrentReading() {
        telemetryStatePort.savedState = new TelemetryState(
                101L,
                SensorSnapshot.from(TelemetryFixtures.canonicalReading(101L, Instant.parse("2026-06-11T10:00:00Z"), 25.0, -80.0), Instant.parse("2026-06-11T10:00:00Z"))
        );
        var reading = TelemetryFixtures.reading(104L, Instant.parse("2026-06-11T10:01:00Z"), 25.01, -80.0);

        service.ingest(reading);

        assertThat(sequenceGapReporter.gap).isNotNull();
        assertThat(sequenceGapReporter.gap.expectedSequenceNumber()).isEqualTo(102L);
        assertThat(sequenceGapReporter.gap.observedSequenceNumber()).isEqualTo(104L);
        assertThat(sequenceGapReporter.gap.missingCount()).isEqualTo(2L);
        assertThat(validatedPublisher.published).isNotNull();
        assertThat(quarantinePublisher.reason).isNull();
    }

    @Test
    void impossibleGpsTeleportIsQuarantined() {
        telemetryStatePort.savedState = new TelemetryState(
                1L,
                SensorSnapshot.from(TelemetryFixtures.canonicalReading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918), Instant.parse("2026-06-11T10:00:00Z"))
        );
        var teleported = TelemetryFixtures.reading(2L, Instant.parse("2026-06-11T10:01:00Z"), 40.7128, -74.0060);

        service.ingest(teleported);

        assertThat(quarantinePublisher.reason).isEqualTo(QuarantineReason.TELEPORTING_GPS);
        assertThat(validatedPublisher.published).isNull();
        assertThat(readingStorePort.saved).isNull();
    }

    @Test
    void normalMovementIsAccepted() {
        telemetryStatePort.savedState = new TelemetryState(
                1L,
                SensorSnapshot.from(TelemetryFixtures.canonicalReading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918), Instant.parse("2026-06-11T10:00:00Z"))
        );
        var reading = TelemetryFixtures.reading(2L, Instant.parse("2026-06-11T10:10:00Z"), 25.7717, -80.1918);

        service.ingest(reading);

        assertThat(validatedPublisher.published).isNotNull();
        assertThat(quarantinePublisher.reason).isNull();
    }

    @Test
    void frozenSensorIsToleratedBrieflyButQuarantinedAfterWindow() {
        var first = TelemetryFixtures.reading(1L, Instant.parse("2026-06-11T10:00:00Z"), 25.7617, -80.1918);
        telemetryStatePort.savedState = new TelemetryState(1L,
                SensorSnapshot.from(TelemetryFixtures.canonicalReading(1L, first.deviceTimestamp(), 25.7617, -80.1918), first.deviceTimestamp()));

        service.ingest(TelemetryFixtures.reading(2L, Instant.parse("2026-06-11T10:00:30Z"), 25.7617, -80.1918));

        assertThat(quarantinePublisher.reason).isNull();
        assertThat(validatedPublisher.published).isNotNull();

        quarantinePublisher.reason = null;
        validatedPublisher.published = null;
        service.ingest(TelemetryFixtures.reading(3L, Instant.parse("2026-06-11T10:01:00Z"), 25.7617, -80.1918));

        assertThat(quarantinePublisher.reason).isEqualTo(QuarantineReason.SENSOR_FROZEN);
        assertThat(validatedPublisher.published).isNull();
    }

    @Test
    void rawPayloadIsArchivedEvenWhenMappingFails() {
        service.ingest(Map.of("device_id", "device-x"));

        assertThat(rawArchivePort.created.rawPayload()).contains("device-x");
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.QUARANTINED);
        assertThat(rawArchivePort.reasonById.get(1L)).isEqualTo(QuarantineReason.BAD_SCHEMA);
    }

    @Test
    void validatedPublishFailurePropagatesAndDoesNotMarkArchiveValidated() {
        validatedPublisher.fail = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("validated publish failed");

        assertThat(readingStorePort.saved).isNotNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.RECEIVED);
        assertThat(rawArchivePort.statusById).doesNotContainValue(ProcessingStatus.VALIDATED);
    }

    @Test
    void quarantinePublishFailurePropagatesAndDoesNotMarkArchiveQuarantined() {
        quarantinePublisher.fail = true;
        var reading = TelemetryFixtures.impossibleReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("quarantine publish failed");

        assertThat(readingStorePort.saved).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.RECEIVED);
        assertThat(rawArchivePort.statusById).doesNotContainValue(ProcessingStatus.QUARANTINED);
    }

    @Test
    void durableReadingStoreFailurePreventsValidatedPublish() {
        readingStorePort.fail = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("reading store failed");

        assertThat(validatedPublisher.published).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.RECEIVED);
    }

    @Test
    void retryAfterFailurePastDedupCheckIsNotTreatedAsDuplicate() {
        readingStorePort.fail = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("reading store failed");

        assertThat(deduplicationPort.checked).isEqualTo(new DeviceKey(reading.deviceId(), reading.sequenceNumber()));
        assertThat(deduplicationPort.markedSeen).isNull();

        readingStorePort.fail = false;
        service.ingest(reading);

        assertThat(validatedPublisher.published).isNotNull();
        assertThat(quarantinePublisher.reason).isNull();
        assertThat(deduplicationPort.markedSeen).isEqualTo(new DeviceKey(reading.deviceId(), reading.sequenceNumber()));
    }

    @Test
    void rawArchiveFailureStopsProcessingBeforeAnyPublish() {
        rawArchivePort.failCreate = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("raw archive failed");

        assertThat(readingStorePort.saved).isNull();
        assertThat(validatedPublisher.published).isNull();
        assertThat(quarantinePublisher.reason).isNull();
    }

    @Test
    void deduplicationStoreFailureFailsClosedWithoutPublishing() {
        deduplicationPort.failOnCheck = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("dedup check failed");

        assertThat(readingStorePort.saved).isNull();
        assertThat(validatedPublisher.published).isNull();
        assertThat(quarantinePublisher.reason).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.RECEIVED);
    }

    @Test
    void telemetryStateLookupFailureFailsClosedAfterDedupCheckButBeforePublish() {
        telemetryStatePort.failFind = true;
        var reading = TelemetryFixtures.validReading();

        assertThatThrownBy(() -> service.ingest(reading))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("state lookup failed");

        assertThat(deduplicationPort.checked).isEqualTo(new DeviceKey(reading.deviceId(), reading.sequenceNumber()));
        assertThat(deduplicationPort.markedSeen).isNull();
        assertThat(readingStorePort.saved).isNull();
        assertThat(validatedPublisher.published).isNull();
        assertThat(rawArchivePort.statusById.get(1L)).isEqualTo(ProcessingStatus.RECEIVED);
    }

    static class FakeDeduplicationPort implements DeduplicationPort {
        boolean duplicate;
        boolean failOnCheck;
        DeviceKey checked;
        DeviceKey markedSeen;
        Set<DeviceKey> seen = new HashSet<>();

        @Override
        public boolean isDuplicate(DeviceKey key) {
            if (failOnCheck) {
                throw new RuntimeException("dedup check failed");
            }
            checked = key;
            return duplicate || seen.contains(key);
        }

        @Override
        public void markSeen(DeviceKey key) {
            markedSeen = key;
            seen.add(key);
        }
    }

    static class CapturingDeviceShadowPort implements DeviceShadowPort {
        CanonicalReading updated;

        @Override
        public void updateShadow(CanonicalReading reading) {
            updated = reading;
        }
    }

    static class CapturingReadingStorePort implements ReadingStorePort {
        CanonicalReading saved;
        boolean fail;

        @Override
        public void save(CanonicalReading reading) {
            if (fail) {
                throw new RuntimeException("reading store failed");
            }
            saved = reading;
        }
    }

    static class CapturingValidatedPublisher implements ValidatedReadingPublisher {
        CanonicalReading published;
        boolean fail;

        @Override
        public void publish(CanonicalReading reading) {
            if (fail) {
                throw new RuntimeException("validated publish failed");
            }
            published = reading;
        }
    }

    static class CapturingQuarantinePublisher implements QuarantinePublisher {
        Reading original;
        Object rawOriginal;
        QuarantineReason reason;
        boolean fail;

        @Override
        public void publish(Reading original, QuarantineReason reason) {
            if (fail) {
                throw new RuntimeException("quarantine publish failed");
            }
            this.original = original;
            this.reason = reason;
        }

        @Override
        public void publishRaw(Object original, QuarantineReason reason) {
            if (fail) {
                throw new RuntimeException("quarantine publish failed");
            }
            this.rawOriginal = original;
            this.reason = reason;
        }
    }

    static class CapturingTelemetryStatePort implements TelemetryStatePort {
        TelemetryState savedState;
        boolean failFind;

        @Override
        public Optional<TelemetryState> findByDeviceAndContainer(String deviceId, String containerId) {
            if (failFind) {
                throw new RuntimeException("state lookup failed");
            }
            return Optional.ofNullable(savedState);
        }

        @Override
        public void save(String deviceId, String containerId, TelemetryState state) {
            savedState = state;
        }
    }

    static class CapturingSequenceGapReporter implements SequenceGapReporter {
        SequenceGap gap;

        @Override
        public void report(SequenceGap gap) {
            this.gap = gap;
        }
    }

    static class CapturingRawArchivePort implements RawTelemetryArchivePort {
        RawTelemetryArchive created;
        boolean failCreate;
        Map<Long, ProcessingStatus> statusById = new HashMap<>();
        Map<Long, QuarantineReason> reasonById = new HashMap<>();

        @Override
        public RawTelemetryArchive create(RawTelemetryArchive archive) {
            if (failCreate) {
                throw new RuntimeException("raw archive failed");
            }
            created = new RawTelemetryArchive(
                    1L,
                    archive.rawPayload(),
                    archive.receivedAt(),
                    archive.deviceId(),
                    archive.containerId(),
                    archive.correlationId(),
                    archive.status(),
                    archive.quarantineReason()
            );
            statusById.put(1L, archive.status());
            return created;
        }

        @Override
        public void updateStatus(long archiveId, ProcessingStatus status, QuarantineReason quarantineReason) {
            statusById.put(archiveId, status);
            reasonById.put(archiveId, quarantineReason);
        }
    }
}

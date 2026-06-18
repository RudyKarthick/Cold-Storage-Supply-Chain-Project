package com.cco.ingestion.domain.service;

import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.model.DeviceKey;
import com.cco.ingestion.domain.model.GeoPoint;
import com.cco.ingestion.domain.model.IngestionCommand;
import com.cco.ingestion.domain.model.ProcessingStatus;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.RawTelemetryArchive;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.model.SequenceGap;
import com.cco.ingestion.domain.model.TelemetryState;
import com.cco.ingestion.domain.model.TemperatureUnit;
import com.cco.ingestion.domain.port.*;
import com.cco.ingestion.domain.validation.TelemetryAnomalyDetector;
import com.cco.ingestion.domain.validation.UnitCanonicalizer;
import com.cco.ingestion.domain.validation.ValidationPipeline;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

@Service
public class IngestionService {

    private final ValidationPipeline validationPipeline;
    private final UnitCanonicalizer unitCanonicalizer;
    private final DeduplicationPort deduplicationPort;
    private final DeviceShadowPort deviceShadowPort;
    private final ReadingStorePort readingStorePort;
    private final ValidatedReadingPublisher validatedPublisher;
    private final QuarantinePublisher quarantinePublisher;
    private final TelemetryStatePort telemetryStatePort;
    private final SequenceGapReporter sequenceGapReporter;
    private final RawTelemetryArchivePort rawTelemetryArchivePort;
    private final TelemetryAnomalyDetector anomalyDetector;
    private final ObjectMapper objectMapper;

    public IngestionService(ValidationPipeline validationPipeline,
                            UnitCanonicalizer unitCanonicalizer,
                            DeduplicationPort deduplicationPort,
                            DeviceShadowPort deviceShadowPort,
                            ReadingStorePort readingStorePort,
                            ValidatedReadingPublisher validatedPublisher,
                            QuarantinePublisher quarantinePublisher,
                            TelemetryStatePort telemetryStatePort,
                            SequenceGapReporter sequenceGapReporter,
                            RawTelemetryArchivePort rawTelemetryArchivePort,
                            TelemetryAnomalyDetector anomalyDetector,
                            ObjectMapper objectMapper) {
        this.validationPipeline = validationPipeline;
        this.unitCanonicalizer = unitCanonicalizer;
        this.deduplicationPort = deduplicationPort;
        this.deviceShadowPort = deviceShadowPort;
        this.readingStorePort = readingStorePort;
        this.validatedPublisher = validatedPublisher;
        this.quarantinePublisher = quarantinePublisher;
        this.telemetryStatePort = telemetryStatePort;
        this.sequenceGapReporter = sequenceGapReporter;
        this.rawTelemetryArchivePort = rawTelemetryArchivePort;
        this.anomalyDetector = anomalyDetector;
        this.objectMapper = objectMapper;
    }

    public void ingest(Object rawPayload) {
        ingest(IngestionCommand.received(rawPayload));
    }

    public void ingest(IngestionCommand command) {
        RawTelemetryArchive archive = archiveReceived(command);
        Reading reading;
        try {
            reading = mapToReading(command.payload());
        } catch (RuntimeException e) {
            quarantinePublisher.publishRaw(command.payload(), QuarantineReason.BAD_SCHEMA);
            markArchived(archive, ProcessingStatus.QUARANTINED, QuarantineReason.BAD_SCHEMA);
            return;
        }

        var result = validationPipeline.run(reading);
        if (!result.passed()) {
            quarantinePublisher.publish(reading, result.reason());
            markArchived(archive, ProcessingStatus.QUARANTINED, result.reason());
            return;
        }

        var key = new DeviceKey(reading.deviceId(), reading.sequenceNumber());
        if (deduplicationPort.isDuplicate(key)) {
            quarantinePublisher.publish(reading, QuarantineReason.DUPLICATE);
            markArchived(archive, ProcessingStatus.QUARANTINED, QuarantineReason.DUPLICATE);
            return;
        }

        var canonical = toCanonical(reading);
        var previousState = telemetryStatePort
                .findByDeviceAndContainer(reading.deviceId(), reading.containerId())
                .orElse(null);
        var anomaly = anomalyDetector.check(canonical, previousState);
        if (!anomaly.passed()) {
            quarantinePublisher.publish(reading, anomaly.reason());
            markArchived(archive, ProcessingStatus.QUARANTINED, anomaly.reason());
            return;
        }

        reportSequenceGapIfAny(canonical, previousState);
        readingStorePort.save(canonical);
        deviceShadowPort.updateShadow(canonical);
        validatedPublisher.publish(canonical);
        deduplicationPort.markSeen(key);
        if (shouldAdvanceTelemetryState(canonical, previousState)) {
            telemetryStatePort.save(
                    canonical.deviceId(),
                    canonical.containerId(),
                    new TelemetryState(
                            canonical.sequenceNumber(),
                            anomalyDetector.nextSnapshot(canonical, previousState)
                    )
            );
        }
        markArchived(archive, ProcessingStatus.VALIDATED, null);
    }

    private boolean shouldAdvanceTelemetryState(CanonicalReading current, TelemetryState previousState) {
        return previousState == null
                || previousState.lastSequenceNumber() == null
                || current.sequenceNumber() >= previousState.lastSequenceNumber();
    }

    private RawTelemetryArchive archiveReceived(IngestionCommand command) {
        var payload = command.payload();
        String deviceId = extractText(payload, "getDeviceId", "device_id", "deviceId");
        String containerId = extractText(payload, "getContainerId", "container_id", "containerId");
        return rawTelemetryArchivePort.create(new RawTelemetryArchive(
                null,
                serializeRawPayload(payload),
                command.receivedAt() == null ? Instant.now() : command.receivedAt(),
                deviceId,
                containerId,
                command.correlationId(),
                ProcessingStatus.RECEIVED,
                null
        ));
    }

    private void markArchived(RawTelemetryArchive archive, ProcessingStatus status, QuarantineReason reason) {
        if (archive != null && archive.id() != null) {
            rawTelemetryArchivePort.updateStatus(archive.id(), status, reason);
        }
    }

    private void reportSequenceGapIfAny(CanonicalReading current, TelemetryState previousState) {
        if (previousState == null || previousState.lastSequenceNumber() == null) {
            return;
        }
        long expected = previousState.lastSequenceNumber() + 1;
        if (current.sequenceNumber() > expected) {
            sequenceGapReporter.report(new SequenceGap(
                    current.deviceId(),
                    expected,
                    current.sequenceNumber(),
                    current.sequenceNumber() - expected,
                    Instant.now()
            ));
        }
    }

    private String serializeRawPayload(Object payload) {
        if (payload instanceof String text) {
            return text;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            return String.valueOf(payload);
        }
    }

    private String extractText(Object payload, String getterName, String... mapKeys) {
        if (payload instanceof String json) {
            try {
                Object decoded = objectMapper.readValue(json, Object.class);
                if (decoded instanceof String nestedJson) {
                    decoded = objectMapper.readValue(nestedJson, Object.class);
                }
                return extractText(decoded, getterName, mapKeys);
            } catch (Exception ignored) {
                return null;
            }
        }
        if (payload instanceof Map<?, ?> map) {
            for (String mapKey : mapKeys) {
                Object value = map.get(mapKey);
                if (value != null) {
                    return value.toString();
                }
            }
            return null;
        }
        if (payload != null) {
            try {
                Method method = payload.getClass().getMethod(getterName);
                Object value = method.invoke(payload);
                return value == null ? null : value.toString();
            } catch (ReflectiveOperationException ignored) {
                return null;
            }
        }
        return null;
    }

    private Reading mapToReading(Object rawPayload) {
        if (rawPayload instanceof Reading reading) {
            return reading;
        }
        if (rawPayload instanceof byte[] bytes) {
            return fromJson(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (rawPayload instanceof String json) {
            return fromJson(json);
        }
        if (rawPayload instanceof Map<?, ?> payload) {
            return fromMap(payload);
        }
        if (isAvroTelemetry(rawPayload)) {
            return fromAvroLikeObject(rawPayload);
        }
        throw new IllegalArgumentException("Unsupported telemetry payload type: "
                + (rawPayload == null ? "null" : rawPayload.getClass().getName()));
    }

    private Reading fromJson(String json) {
        try {
            Object decoded = objectMapper.readValue(json, Object.class);
            if (decoded instanceof String nestedJson) {
                decoded = objectMapper.readValue(nestedJson, Object.class);
            }
            if (decoded instanceof Map<?, ?> map) {
                return fromMap(map);
            }
            throw new IllegalArgumentException("Telemetry JSON must be an object");
        } catch (Exception e) {
            throw new IllegalArgumentException("Unreadable telemetry JSON", e);
        }
    }

    private boolean isAvroTelemetry(Object payload) {
        return payload != null
                && "com.cco.events.telemetry.RawTelemetry".equals(payload.getClass().getName());
    }

    private Reading fromAvroLikeObject(Object telemetry) {
        return new Reading(
                text(requiredGetter(telemetry, "getDeviceId")),
                text(requiredGetter(telemetry, "getContainerId")),
                toLong(requiredGetter(telemetry, "getSequenceNumber")),
                toInstant(requiredGetter(telemetry, "getDeviceTimestamp")),
                toDouble(requiredGetter(telemetry, "getTemperature")),
                TemperatureUnit.valueOf(requiredGetter(telemetry, "getTemperatureUnit").toString()),
                toDouble(requiredGetter(telemetry, "getRelativeHumidity")),
                new GeoPoint(
                        toDouble(requiredGetter(telemetry, "getLatitude")),
                        toDouble(requiredGetter(telemetry, "getLongitude"))
                ),
                toBoolean(requiredGetter(telemetry, "getDoorOpen")),
                toDouble(requiredGetter(telemetry, "getBatteryVoltage"))
        );
    }

    private Reading fromMap(Map<?, ?> payload) {
        Object temperature = requiredAny(payload, "temperature", "temperature_celsius", "temperatureCelsius", "temperatureC");
        TemperatureUnit temperatureUnit = hasAny(payload, "temperatureC", "temperatureCelsius", "temperature_celsius")
                ? TemperatureUnit.CELSIUS
                : TemperatureUnit.valueOf(requiredString(payload, "temperature_unit", "temperatureUnit"));
        return new Reading(
                requiredString(payload, "device_id", "deviceId"),
                requiredString(payload, "container_id", "containerId"),
                requiredLong(payload, "sequence_number", "sequenceNumber"),
                requiredInstant(payload, "device_timestamp", "deviceTimestamp"),
                toDouble(temperature),
                temperatureUnit,
                requiredDouble(payload, "relative_humidity", "relativeHumidity", "humidity"),
                new GeoPoint(
                        requiredDouble(payload, "latitude", "lat"),
                        requiredDouble(payload, "longitude", "lon", "lng")
                ),
                optionalBoolean(payload, "door_open", "doorOpen"),
                requiredDouble(payload, "battery_voltage", "batteryVoltage")
        );
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private Object requiredGetter(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return Objects.requireNonNull(method.invoke(target), "Missing Avro field: " + methodName);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Unreadable Avro telemetry field: " + methodName, e);
        }
    }

    private String requiredString(Map<?, ?> payload, String... fields) {
        Object value = requiredAny(payload, fields);
        return value.toString();
    }

    private long requiredLong(Map<?, ?> payload, String... fields) {
        Object value = requiredAny(payload, fields);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private double requiredDouble(Map<?, ?> payload, String... fields) {
        Object value = requiredAny(payload, fields);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString());
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString());
    }

    private Instant requiredInstant(Map<?, ?> payload, String... fields) {
        Object value = requiredAny(payload, fields);
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Number epochMillis) {
            return Instant.ofEpochMilli(epochMillis.longValue());
        }
        return Instant.parse(value.toString());
    }

    private Instant toInstant(Object value) {
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Number epochMillis) {
            return Instant.ofEpochMilli(epochMillis.longValue());
        }
        return Instant.parse(value.toString());
    }

    private boolean toBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString());
    }

    private boolean optionalBoolean(Map<?, ?> payload, String... fields) {
        Object value = firstPresent(payload, fields);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString());
    }

    private Object requiredAny(Map<?, ?> payload, String... fields) {
        Object value = firstPresent(payload, fields);
        if (value == null) {
            throw new NullPointerException("Missing field: " + String.join("/", fields));
        }
        return value;
    }

    private Object firstPresent(Map<?, ?> payload, String... fields) {
        for (String field : fields) {
            Object value = payload.get(field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private boolean hasAny(Map<?, ?> payload, String... fields) {
        return firstPresent(payload, fields) != null;
    }

    private CanonicalReading toCanonical(Reading r) {
        double celsius = unitCanonicalizer.toCelsius(r.temperature(), r.temperatureUnit());
        return new CanonicalReading(
                r.deviceId(), r.containerId(), r.sequenceNumber(),
                r.deviceTimestamp(), Instant.now(),
                celsius, r.relativeHumidity(), r.location(),
                r.doorOpen(), r.batteryVoltage()
        );
    }
}

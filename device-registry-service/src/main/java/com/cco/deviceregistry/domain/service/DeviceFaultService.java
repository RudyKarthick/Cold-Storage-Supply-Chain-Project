package com.cco.deviceregistry.domain.service;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import com.cco.deviceregistry.domain.model.AlertType;
import com.cco.deviceregistry.domain.model.DeviceAlert;
import com.cco.deviceregistry.domain.model.DeviceShadow;
import com.cco.deviceregistry.domain.port.DeviceAlertPublisher;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class DeviceFaultService {

    private final DeviceShadowPort deviceShadowPort;
    private final DeviceAlertPublisher deviceAlertPublisher;
    private final DeviceRegistryProperties properties;
    private final MeterRegistry meterRegistry;

    public DeviceFaultService(DeviceShadowPort deviceShadowPort,
                              DeviceAlertPublisher deviceAlertPublisher,
                              DeviceRegistryProperties properties,
                              MeterRegistry meterRegistry) {
        this.deviceShadowPort = deviceShadowPort;
        this.deviceAlertPublisher = deviceAlertPublisher;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public void evaluateTelemetry(Map<String, Object> telemetry) {
        DeviceShadow current = fromTelemetry(telemetry);
        if (current.batteryVoltage() != null && current.batteryVoltage() < properties.getBatteryThreshold()) {
            publish(current, AlertType.LOW_BATTERY, Map.of(
                    "batteryVoltage", current.batteryVoltage(),
                    "threshold", properties.getBatteryThreshold()
            ));
            meterRegistry.counter("device.fault.low_battery").increment();
        }

        deviceShadowPort.findByDeviceId(current.deviceId())
                .filter(previous -> current.sameSensorValues(previous))
                .filter(previous -> previous.frozenSince() != null)
                .filter(previous -> !previous.frozenSensorAlerted())
                .filter(previous -> Duration.between(previous.frozenSince(), current.lastTelemetryAt()).abs().toSeconds()
                        >= properties.getFrozenSensorWindowSeconds())
                .ifPresent(previous -> {
                    publish(current, AlertType.FROZEN_SENSOR, Map.of(
                            "frozenSeconds", Duration.between(previous.frozenSince(), current.lastTelemetryAt()).abs().toSeconds()
                    ));
                    meterRegistry.counter("device.fault.frozen_sensor").increment();
                    deviceShadowPort.save(previous.markFrozenSensorAlerted());
                });
    }

    private void publish(DeviceShadow shadow, AlertType type, Map<String, Object> details) {
        deviceAlertPublisher.publish(new DeviceAlert(
                UUID.randomUUID().toString(),
                shadow.deviceId(),
                shadow.containerId(),
                type,
                shadow.lastTelemetryAt(),
                details
        ));
    }

    private DeviceShadow fromTelemetry(Map<String, Object> telemetry) {
        Instant telemetryAt = requiredInstant(telemetry, "device_timestamp", "deviceTimestamp");
        return new DeviceShadow(
                requiredText(telemetry, "device_id", "deviceId"),
                requiredText(telemetry, "container_id", "containerId"),
                telemetryAt,
                optionalDouble(telemetry, "temperature_celsius", "temperatureCelsius", "temperature"),
                optionalDouble(telemetry, "relative_humidity", "relativeHumidity"),
                optionalDouble(telemetry, "battery_voltage", "batteryVoltage"),
                optionalBoolean(telemetry, "door_open", "doorOpen"),
                null,
                false,
                false,
                telemetryAt,
                telemetry
        );
    }

    private String requiredText(Map<String, Object> telemetry, String snakeKey, String camelKey) {
        Object value = firstValue(telemetry, snakeKey, camelKey);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing telemetry field: " + snakeKey);
        }
        return value.toString();
    }

    private Instant requiredInstant(Map<String, Object> telemetry, String snakeKey, String camelKey) {
        Object value = firstValue(telemetry, snakeKey, camelKey);
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value == null) {
            throw new IllegalArgumentException("Missing telemetry field: " + snakeKey);
        }
        return Instant.parse(value.toString());
    }

    private Double optionalDouble(Map<String, Object> telemetry, String... keys) {
        Object value = firstValue(telemetry, keys);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString());
    }

    private Boolean optionalBoolean(Map<String, Object> telemetry, String... keys) {
        Object value = firstValue(telemetry, keys);
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString());
    }

    private Object firstValue(Map<String, Object> telemetry, String... keys) {
        for (String key : keys) {
            if (telemetry.containsKey(key)) {
                return telemetry.get(key);
            }
        }
        return null;
    }
}

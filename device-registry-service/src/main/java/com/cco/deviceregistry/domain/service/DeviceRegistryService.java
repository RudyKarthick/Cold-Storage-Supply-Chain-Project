package com.cco.deviceregistry.domain.service;

import com.cco.deviceregistry.api.dto.DeviceView;
import com.cco.deviceregistry.domain.model.Device;
import com.cco.deviceregistry.domain.model.DeviceLiveness;
import com.cco.deviceregistry.domain.model.DeviceShadow;
import com.cco.deviceregistry.domain.port.CalibrationStorePort;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import com.cco.deviceregistry.domain.port.DeviceStorePort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DeviceRegistryService {

    private final DeviceStorePort deviceStorePort;
    private final DeviceShadowPort deviceShadowPort;
    private final CalibrationStorePort calibrationStorePort;

    public DeviceRegistryService(DeviceStorePort deviceStorePort,
                                 DeviceShadowPort deviceShadowPort,
                                 CalibrationStorePort calibrationStorePort) {
        this.deviceStorePort = deviceStorePort;
        this.deviceShadowPort = deviceShadowPort;
        this.calibrationStorePort = calibrationStorePort;
    }

    public Optional<DeviceView> findDeviceView(String deviceId) {
        Optional<DeviceShadow> shadow = deviceShadowPort.findByDeviceId(deviceId);
        return deviceStorePort.findByDeviceId(deviceId)
                .map(device -> new DeviceView(
                        device.deviceId(),
                        device.containerId(),
                        device.carrierId(),
                        device.latitude(),
                        device.longitude(),
                        shadow.map(DeviceShadow::liveness).orElse(DeviceLiveness.TELEMETRY_LOST),
                        shadow.map(DeviceShadow::lastTelemetryAt).orElse(null),
                        List.of(),
                        calibrationStorePort.findCalibrationByDeviceId(device.deviceId()).stream()
                                .map(record -> record.calibrationId())
                                .toList()
                ));
    }

    public DeviceView registerDevice(Device device) {
        Device normalized = new Device(
                device.deviceId(),
                device.containerId(),
                device.carrierId(),
                device.registeredAt() == null ? Instant.now() : device.registeredAt(),
                true,
                device.latitude(),
                device.longitude()
        );
        deviceStorePort.save(normalized);
        return findDeviceView(normalized.deviceId()).orElseThrow();
    }

    public void observeValidatedTelemetry(Map<String, Object> telemetry) {
        String deviceId = requiredText(telemetry, "device_id", "deviceId");
        String containerId = requiredText(telemetry, "container_id", "containerId");
        Instant telemetryAt = requiredInstant(telemetry, "device_timestamp", "deviceTimestamp");

        Optional<DeviceShadow> existing = deviceShadowPort.findByDeviceId(deviceId);
        if (existing.isPresent() && existing.get().lastTelemetryAt() != null
                && telemetryAt.isBefore(existing.get().lastTelemetryAt())) {
            return;
        }

        DeviceShadow current = fromTelemetry(telemetry, telemetryAt, existing.orElse(null));
        deviceShadowPort.save(current);
    }

    public void observeLifecycleEvent(Map<String, Object> lifecycleEvent) {
        // TODO SEC-IOT-01, DR-IDENT-01: create/update device identity and certificate metadata.
    }

    private DeviceShadow fromTelemetry(Map<String, Object> telemetry, Instant telemetryAt, DeviceShadow previous) {
        DeviceShadow newValues = new DeviceShadow(
                requiredText(telemetry, "device_id", "deviceId"),
                requiredText(telemetry, "container_id", "containerId"),
                telemetryAt,
                optionalDouble(telemetry, "temperature_celsius", "temperatureCelsius", "temperature"),
                optionalDouble(telemetry, "relative_humidity", "relativeHumidity"),
                optionalDouble(telemetry, "battery_voltage", "batteryVoltage"),
                optionalBoolean(telemetry, "door_open", "doorOpen"),
                DeviceLiveness.LIVE,
                false,
                previous != null && previous.frozenSensorAlerted(),
                telemetryAt,
                telemetry
        );
        Instant frozenSince = previous != null && newValues.sameSensorValues(previous)
                ? previous.frozenSince()
                : telemetryAt;
        boolean frozenAlerted = previous != null && newValues.sameSensorValues(previous)
                && previous.frozenSensorAlerted();
        return new DeviceShadow(
                newValues.deviceId(),
                newValues.containerId(),
                newValues.lastTelemetryAt(),
                newValues.temperatureCelsius(),
                newValues.relativeHumidity(),
                newValues.batteryVoltage(),
                newValues.doorOpen(),
                DeviceLiveness.LIVE,
                false,
                frozenAlerted,
                frozenSince,
                newValues.rawState()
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

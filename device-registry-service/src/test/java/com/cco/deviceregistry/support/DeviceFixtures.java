package com.cco.deviceregistry.support;

import com.cco.deviceregistry.domain.model.Device;
import com.cco.deviceregistry.domain.model.DeviceLiveness;
import com.cco.deviceregistry.domain.model.DeviceShadow;

import java.time.Instant;
import java.util.Map;

public final class DeviceFixtures {

    private DeviceFixtures() {
    }

    public static Device device() {
        // TODO DR-IDENT-01: expand fixture once identity use cases are implemented.
        return new Device("device-1", "container-1", "carrier-1", Instant.parse("2026-06-11T10:00:00Z"), true,
                25.7617, -80.1918);
    }

    public static DeviceShadow shadow() {
        // TODO FR-ING-08: expand fixture with real last-known-state samples.
        return new DeviceShadow(
                "device-1",
                "container-1",
                Instant.parse("2026-06-11T10:00:00Z"),
                4.0,
                80.0,
                3.7,
                false,
                DeviceLiveness.LIVE,
                false,
                false,
                Instant.parse("2026-06-11T10:00:00Z"),
                Map.of()
        );
    }

    public static Map<String, Object> telemetry(String deviceId,
                                                String containerId,
                                                String timestamp,
                                                double temperatureCelsius,
                                                double humidity,
                                                double batteryVoltage) {
        return Map.of(
                "device_id", deviceId,
                "container_id", containerId,
                "device_timestamp", timestamp,
                "temperature_celsius", temperatureCelsius,
                "relative_humidity", humidity,
                "battery_voltage", batteryVoltage,
                "door_open", false
        );
    }
}

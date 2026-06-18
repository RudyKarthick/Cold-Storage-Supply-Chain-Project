package com.cco.deviceregistry.domain.model;

import java.time.Instant;
import java.util.Map;

public record DeviceShadow(
        String deviceId,
        String containerId,
        Instant lastTelemetryAt,
        Double temperatureCelsius,
        Double relativeHumidity,
        Double batteryVoltage,
        Boolean doorOpen,
        DeviceLiveness liveness,
        boolean telemetryLostAlerted,
        boolean frozenSensorAlerted,
        Instant frozenSince,
        Map<String, Object> rawState
) {
    public DeviceShadow markTelemetryLost() {
        return new DeviceShadow(
                deviceId,
                containerId,
                lastTelemetryAt,
                temperatureCelsius,
                relativeHumidity,
                batteryVoltage,
                doorOpen,
                DeviceLiveness.TELEMETRY_LOST,
                true,
                frozenSensorAlerted,
                frozenSince,
                rawState
        );
    }

    public DeviceShadow markLive() {
        return new DeviceShadow(
                deviceId,
                containerId,
                lastTelemetryAt,
                temperatureCelsius,
                relativeHumidity,
                batteryVoltage,
                doorOpen,
                DeviceLiveness.LIVE,
                false,
                frozenSensorAlerted,
                frozenSince,
                rawState
        );
    }

    public DeviceShadow markFrozenSensorAlerted() {
        return new DeviceShadow(
                deviceId,
                containerId,
                lastTelemetryAt,
                temperatureCelsius,
                relativeHumidity,
                batteryVoltage,
                doorOpen,
                liveness,
                telemetryLostAlerted,
                true,
                frozenSince,
                rawState
        );
    }

    public boolean sameSensorValues(DeviceShadow other) {
        return other != null
                && java.util.Objects.equals(temperatureCelsius, other.temperatureCelsius)
                && java.util.Objects.equals(relativeHumidity, other.relativeHumidity)
                && java.util.Objects.equals(batteryVoltage, other.batteryVoltage)
                && java.util.Objects.equals(doorOpen, other.doorOpen);
    }
}

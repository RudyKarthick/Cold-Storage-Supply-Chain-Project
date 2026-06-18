package com.cco.events.telemetry;

import com.cco.events.common.GeoPoint;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ValidatedTelemetry(
        @JsonAlias("device_id") String deviceId,
        @JsonAlias("container_id") String containerId,
        @JsonAlias("sequence_number") long sequenceNumber,
        @JsonAlias("device_timestamp") Instant deviceTimestamp,
        @JsonAlias("ingested_at") Instant ingestedAt,
        @JsonAlias("temperature_celsius") double temperatureCelsius,
        @JsonAlias("relative_humidity") double relativeHumidity,
        GeoPoint location,
        @JsonAlias("door_open") boolean doorOpen,
        @JsonAlias("battery_voltage") double batteryVoltage
) {
}

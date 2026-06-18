package com.cco.ingestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "cco.ingestion")
public class IngestionProperties {

    private int dedupWindowMinutes = 10;
    private double maxGpsJumpKm = 500.0;
    private double maxGpsSpeedKph = 180.0;
    private long frozenSensorWindowSeconds = 3600;
    private double minTemperatureCelsius = -50.0;
    private double maxTemperatureCelsius = 60.0;
    private Duration kafkaPublishTimeout = Duration.ofSeconds(5);

    public int getDedupWindowMinutes() { return dedupWindowMinutes; }
    public void setDedupWindowMinutes(int dedupWindowMinutes) { this.dedupWindowMinutes = dedupWindowMinutes; }

    public double getMaxGpsJumpKm() { return maxGpsJumpKm; }
    public void setMaxGpsJumpKm(double maxGpsJumpKm) { this.maxGpsJumpKm = maxGpsJumpKm; }

    public double getMaxGpsSpeedKph() { return maxGpsSpeedKph; }
    public void setMaxGpsSpeedKph(double maxGpsSpeedKph) { this.maxGpsSpeedKph = maxGpsSpeedKph; }

    public long getFrozenSensorWindowSeconds() { return frozenSensorWindowSeconds; }
    public void setFrozenSensorWindowSeconds(long frozenSensorWindowSeconds) {
        this.frozenSensorWindowSeconds = frozenSensorWindowSeconds;
    }

    public double getMinTemperatureCelsius() { return minTemperatureCelsius; }
    public void setMinTemperatureCelsius(double minTemperatureCelsius) { this.minTemperatureCelsius = minTemperatureCelsius; }

    public double getMaxTemperatureCelsius() { return maxTemperatureCelsius; }
    public void setMaxTemperatureCelsius(double maxTemperatureCelsius) { this.maxTemperatureCelsius = maxTemperatureCelsius; }

    public Duration getKafkaPublishTimeout() { return kafkaPublishTimeout; }
    public void setKafkaPublishTimeout(Duration kafkaPublishTimeout) { this.kafkaPublishTimeout = kafkaPublishTimeout; }
}

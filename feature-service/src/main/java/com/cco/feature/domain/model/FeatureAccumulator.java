package com.cco.feature.domain.model;

import java.time.Instant;

public record FeatureAccumulator(
        String batchId,
        String containerId,
        long readingCount,
        double temperatureSum,
        double temperatureSumSquares,
        double humidityDeviationSum,
        long doorOpenEvents,
        ExcursionStats excursionStats,
        Instant firstReadingAt,
        Instant lastReadingAt,
        long outOfOrderReadings
) {
    public static FeatureAccumulator empty(String batchId, String containerId, Instant timestamp) {
        return new FeatureAccumulator(
                batchId,
                containerId,
                0,
                0.0,
                0.0,
                0.0,
                0,
                new ExcursionStats(0, 0.0, 0.0),
                timestamp,
                timestamp,
                0
        );
    }

    public double rollingTemperatureMean() {
        return readingCount == 0 ? 0.0 : temperatureSum / readingCount;
    }

    public double rollingTemperatureVariance() {
        if (readingCount <= 1) {
            return 0.0;
        }
        double mean = rollingTemperatureMean();
        return Math.max(0.0, (temperatureSumSquares / readingCount) - (mean * mean));
    }

    public double humidityDeviation() {
        return readingCount == 0 ? 0.0 : humidityDeviationSum / readingCount;
    }

    public java.time.Duration timeInTransit() {
        if (firstReadingAt == null || lastReadingAt == null || lastReadingAt.isBefore(firstReadingAt)) {
            return java.time.Duration.ZERO;
        }
        return java.time.Duration.between(firstReadingAt, lastReadingAt);
    }

    public FeatureVector toFeatureVector() {
        return new FeatureVector(
                batchId,
                containerId,
                lastReadingAt,
                rollingTemperatureMean(),
                rollingTemperatureVariance(),
                excursionStats.count(),
                excursionStats.cumulativeMagnitudeCelsius(),
                excursionStats.cumulativeDegreeHours(),
                humidityDeviation(),
                doorOpenEvents,
                timeInTransit()
        );
    }
}

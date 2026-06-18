package com.cco.feature.domain.service;

import com.cco.feature.domain.model.FeatureAccumulator;
import com.cco.feature.domain.model.ExcursionStats;
import com.cco.feature.domain.model.ThermalTolerance;
import com.cco.feature.domain.model.ValidatedReading;

import java.time.Duration;
import java.time.Instant;

public class FeatureComputation {

    private static final double TARGET_RELATIVE_HUMIDITY = 85.0;

    public FeatureAccumulator accumulate(FeatureAccumulator previous,
                                         ValidatedReading reading,
                                         ThermalTolerance tolerance) {
        if (reading == null) {
            throw new IllegalArgumentException("reading is required");
        }
        if (tolerance == null) {
            throw new IllegalArgumentException("tolerance is required");
        }

        FeatureAccumulator base = previous == null
                ? FeatureAccumulator.empty(resolveBatchId(reading), reading.containerId(), reading.deviceTimestamp())
                : previous;

        Instant readingAt = reading.deviceTimestamp();
        boolean outOfOrder = readingAt.isBefore(base.lastReadingAt());
        double elapsedHours = outOfOrder ? 0.0 : Duration.between(base.lastReadingAt(), readingAt).toMillis() / 3_600_000.0;

        double excursionMagnitude = Math.max(0.0, reading.temperatureCelsius() - tolerance.maxTempCelsius());
        long excursionCount = excursionMagnitude > 0.0 ? 1 : 0;
        double degreeHours = excursionMagnitude * elapsedHours;

        ExcursionStats previousStats = base.excursionStats();
        ExcursionStats nextStats = new ExcursionStats(
                previousStats.count() + excursionCount,
                previousStats.cumulativeMagnitudeCelsius() + excursionMagnitude,
                previousStats.cumulativeDegreeHours() + Math.max(0.0, degreeHours)
        );

        Instant firstReadingAt = base.firstReadingAt().isAfter(readingAt) ? readingAt : base.firstReadingAt();
        Instant lastReadingAt = outOfOrder ? base.lastReadingAt() : readingAt;

        return new FeatureAccumulator(
                base.batchId(),
                base.containerId(),
                base.readingCount() + 1,
                base.temperatureSum() + reading.temperatureCelsius(),
                base.temperatureSumSquares() + (reading.temperatureCelsius() * reading.temperatureCelsius()),
                base.humidityDeviationSum() + Math.abs(reading.relativeHumidity() - TARGET_RELATIVE_HUMIDITY),
                base.doorOpenEvents() + (reading.doorOpen() ? 1 : 0),
                nextStats,
                firstReadingAt,
                lastReadingAt,
                base.outOfOrderReadings() + (outOfOrder ? 1 : 0)
        );
    }

    private String resolveBatchId(ValidatedReading reading) {
        if (reading.batchId() != null && !reading.batchId().isBlank()) {
            return reading.batchId();
        }
        return reading.containerId();
    }
}

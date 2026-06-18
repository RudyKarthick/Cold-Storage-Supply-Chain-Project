package com.cco.feature.domain.model;

import java.time.Duration;
import java.time.Instant;

public record FeatureVector(
        String batchId,
        String containerId,
        Instant asOf,
        double rollingTemperatureMean,
        double rollingTemperatureVariance,
        long excursionCount,
        double excursionMagnitudeCelsius,
        double cumulativeDegreeHours,
        double humidityDeviation,
        long doorOpenEvents,
        Duration timeInTransit
) {
}

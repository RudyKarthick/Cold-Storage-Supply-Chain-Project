package com.cco.feature.domain.model;

public record ExcursionStats(
        long count,
        double cumulativeMagnitudeCelsius,
        double cumulativeDegreeHours
) {
}

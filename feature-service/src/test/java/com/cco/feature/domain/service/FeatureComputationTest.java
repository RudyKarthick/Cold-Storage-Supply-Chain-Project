package com.cco.feature.domain.service;

import com.cco.feature.domain.model.FeatureAccumulator;
import com.cco.feature.domain.model.ThermalTolerance;
import com.cco.feature.support.ReadingFixtures;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class FeatureComputationTest {

    private static final ThermalTolerance SALMON_TOLERANCE = new ThermalTolerance(-2.0, 4.0, 0.0);
    private final FeatureComputation computation = new FeatureComputation();

    @Test
    void computesMeanVarianceDoorCountHumidityDeviationAndTransitTime() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 80.0, false, 1), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 6.0, 90.0, true, 2), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T12:00:00Z"), 4.0, 85.0, true, 3), SALMON_TOLERANCE);

        var vector = state.toFeatureVector();

        assertThat(vector.rollingTemperatureMean()).isEqualTo(4.0);
        assertThat(vector.rollingTemperatureVariance()).isCloseTo(8.0 / 3.0, within(1.0e-9));
        assertThat(vector.excursionCount()).isEqualTo(1);
        assertThat(vector.excursionMagnitudeCelsius()).isEqualTo(2.0);
        assertThat(vector.cumulativeDegreeHours()).isEqualTo(2.0);
        assertThat(vector.doorOpenEvents()).isEqualTo(2);
        assertThat(vector.humidityDeviation()).isEqualTo(10.0 / 3.0);
        assertThat(vector.timeInTransit()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void computesExcursionCountMagnitudeAndDegreeHoursAboveMaxLimit() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 85.0, false, 1), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 7.0, 85.0, false, 2), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T13:00:00Z"), 5.0, 85.0, false, 3), SALMON_TOLERANCE);

        var vector = state.toFeatureVector();

        assertThat(vector.excursionCount()).isEqualTo(2);
        assertThat(vector.excursionMagnitudeCelsius()).isEqualTo(4.0);
        assertThat(vector.cumulativeDegreeHours()).isEqualTo(5.0);
    }

    @Test
    void outOfOrderReadingIsCountedButCannotCreateNegativeElapsedDose() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T12:00:00Z"), 8.0, 85.0, false, 2), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 8.0, 85.0, false, 1), SALMON_TOLERANCE);

        assertThat(state.readingCount()).isEqualTo(2);
        assertThat(state.outOfOrderReadings()).isEqualTo(1);
        assertThat(state.lastReadingAt()).isEqualTo(Instant.parse("2026-06-11T12:00:00Z"));
        var vector = state.toFeatureVector();
        assertThat(vector.cumulativeDegreeHours()).isZero();
        assertThat(vector.timeInTransit()).isEqualTo(Duration.ofHours(1));
        assertThat(vector.asOf()).isEqualTo(Instant.parse("2026-06-11T12:00:00Z"));
        assertThat(vector.rollingTemperatureMean()).isEqualTo(8.0);
        assertThat(vector.excursionCount()).isEqualTo(2);
        assertThat(vector.excursionMagnitudeCelsius()).isEqualTo(8.0);
    }

    @Test
    void missingBatchIdFallsBackToContainerIdAsSafeAggregationKey() {
        var reading = ReadingFixtures.reading(
                null, "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 85.0, false, 1);

        var state = computation.accumulate(null, reading, SALMON_TOLERANCE);

        assertThat(state.batchId()).isEqualTo("container-1");
        assertThat(state.toFeatureVector().batchId()).isEqualTo("container-1");
        assertThat(state.toFeatureVector().containerId()).isEqualTo("container-1");
    }

    @Test
    void sameTimestampDoesNotAddElapsedDoseOrNegativeTransitTime() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 8.0, 85.0, false, 1), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 8.0, 85.0, false, 2), SALMON_TOLERANCE);

        var vector = state.toFeatureVector();

        assertThat(vector.cumulativeDegreeHours()).isZero();
        assertThat(vector.timeInTransit()).isZero();
        assertThat(state.outOfOrderReadings()).isZero();
        assertThat(vector.excursionCount()).isEqualTo(2);
        assertThat(vector.excursionMagnitudeCelsius()).isEqualTo(8.0);
    }

    @Test
    void reversedTimestampDoesNotReduceExistingDoseOrTransitTime() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 8.0, 85.0, false, 1), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 8.0, 85.0, false, 2), SALMON_TOLERANCE);
        double doseBeforeOutOfOrder = state.toFeatureVector().cumulativeDegreeHours();

        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:30:00Z"), 8.0, 85.0, false, 3), SALMON_TOLERANCE);

        var vector = state.toFeatureVector();

        assertThat(doseBeforeOutOfOrder).isEqualTo(4.0);
        assertThat(vector.cumulativeDegreeHours()).isEqualTo(doseBeforeOutOfOrder);
        assertThat(vector.timeInTransit()).isEqualTo(Duration.ofHours(1));
        assertThat(state.outOfOrderReadings()).isEqualTo(1);
    }

    @Test
    void humidityExtremesContributeAbsoluteDeviationFromTargetHumidity() {
        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 0.0, false, 1), SALMON_TOLERANCE);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 2.0, 100.0, false, 2), SALMON_TOLERANCE);

        var vector = state.toFeatureVector();

        assertThat(vector.humidityDeviation()).isEqualTo(50.0);
        assertThat(vector.rollingTemperatureMean()).isEqualTo(2.0);
        assertThat(vector.timeInTransit()).isEqualTo(Duration.ofHours(1));
    }
}

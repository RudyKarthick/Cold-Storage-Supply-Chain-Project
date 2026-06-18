package com.cco.feature.domain.service;

import com.cco.feature.domain.model.FeatureAccumulator;
import com.cco.feature.domain.model.ThermalTolerance;
import com.cco.feature.support.ReadingFixtures;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class IrreversibilityTest {

    @Test
    void cumulativeDoseNeverDecreasesWhenTemperatureReturnsToRange() {
        var computation = new FeatureComputation();
        var tolerance = new ThermalTolerance(-2.0, 4.0, 0.0);

        FeatureAccumulator state = null;
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 8.0, 85.0, false, 1), tolerance);
        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 8.0, 85.0, false, 2), tolerance);
        double doseAfterExcursion = state.toFeatureVector().cumulativeDegreeHours();

        state = computation.accumulate(state, ReadingFixtures.reading(
                "batch-1", "container-1", Instant.parse("2026-06-11T12:00:00Z"), 2.0, 85.0, false, 3), tolerance);

        assertThat(doseAfterExcursion).isEqualTo(4.0);
        assertThat(state.toFeatureVector().cumulativeDegreeHours()).isEqualTo(doseAfterExcursion);
    }
}

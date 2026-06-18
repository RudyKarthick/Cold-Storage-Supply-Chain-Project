package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.TemperatureUnit;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class UnitCanonicalizerTest {

    private final UnitCanonicalizer canonicalizer = new UnitCanonicalizer();

    @Test
    void celsiusPassthroughUnchanged() {
        double result = canonicalizer.toCelsius(4.0, TemperatureUnit.CELSIUS);
        assertThat(result).isCloseTo(4.0, within(0.001));
    }

    @Test
    void fahrenheitConvertedCorrectly() {
        double result = canonicalizer.toCelsius(32.0, TemperatureUnit.FAHRENHEIT);
        assertThat(result).isCloseTo(0.0, within(0.001));
    }

    @Test
    void extremeFahrenheitFlaggedAsUnitFlip() {
        var reading = ValidationTestFixtures.readingWithTemperature(200.0, TemperatureUnit.FAHRENHEIT);
        var result = canonicalizer.canonicalize(reading);
        assertThat(result.passed()).isFalse();
    }

    @Test
    void normalCelsiusReadingPasses() {
        var reading = ValidationTestFixtures.readingWithTemperature(2.0, TemperatureUnit.CELSIUS);
        var result = canonicalizer.canonicalize(reading);
        assertThat(result.passed()).isTrue();
    }
}

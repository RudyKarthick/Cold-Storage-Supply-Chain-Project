package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.TemperatureUnit;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhysicalPlausibilityCheckTest {

    private final PhysicalPlausibilityCheck check = new PhysicalPlausibilityCheck();

    @Test
    void negativeKelvinTemperatureQuarantined() {
        var reading = ValidationTestFixtures.readingWithTemperature(-300.0, TemperatureUnit.CELSIUS);
        var result = check.check(reading);
        assertThat(result.passed()).isFalse();
        assertThat(result.reason()).isEqualTo(QuarantineReason.NEGATIVE_KELVIN);
    }

    @Test
    void humidityAbove100Quarantined() {
        var reading = ValidationTestFixtures.readingWithHumidity(101.0);
        var result = check.check(reading);
        assertThat(result.passed()).isFalse();
        assertThat(result.reason()).isEqualTo(QuarantineReason.HUMIDITY_OUT_OF_RANGE);
    }

    @Test
    void validReadingPasses() {
        var reading = ValidationTestFixtures.validReading();
        var result = check.check(reading);
        assertThat(result.passed()).isTrue();
    }
}

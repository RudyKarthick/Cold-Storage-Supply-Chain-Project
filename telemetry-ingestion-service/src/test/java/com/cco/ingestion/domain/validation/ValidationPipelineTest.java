package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.TemperatureUnit;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationPipelineTest {

    private final ValidationPipeline pipeline = new ValidationPipeline(
            new SchemaValidator(),
            new UnitCanonicalizer(),
            new PhysicalPlausibilityCheck()
    );

    @Test
    void validReadingPassesPipeline() {
        var result = pipeline.run(ValidationTestFixtures.validReading());
        assertThat(result.passed()).isTrue();
    }

    @Test
    void missingDeviceIdFailsAtSchemaValidator() {
        var reading = ValidationTestFixtures.readingWithDeviceId(null);
        var result = pipeline.run(reading);
        assertThat(result.passed()).isFalse();
        assertThat(result.reason()).isEqualTo(QuarantineReason.BAD_SCHEMA);
    }

    @Test
    void negativeKelvinFailsAtPlausibilityCheck() {
        var reading = ValidationTestFixtures.readingWithTemperature(-300.0, TemperatureUnit.CELSIUS);
        var result = pipeline.run(reading);
        assertThat(result.passed()).isFalse();
        assertThat(result.reason()).isEqualTo(QuarantineReason.NEGATIVE_KELVIN);
    }
}

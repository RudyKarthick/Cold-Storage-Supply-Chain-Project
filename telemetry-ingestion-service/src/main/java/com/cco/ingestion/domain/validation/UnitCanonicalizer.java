package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.model.TemperatureUnit;
import org.springframework.stereotype.Component;

/**
 * Normalizes temperature to Celsius. Detects mid-stream unit flips (EC-SEN-09, DR-UNITS-02).
 */
@Component
public class UnitCanonicalizer {

    private static final double MIN_PLAUSIBLE_CELSIUS = -50.0;
    private static final double MAX_PLAUSIBLE_CELSIUS = 60.0;

    public ValidationResult canonicalize(Reading reading) {
        double celsius = reading.temperatureUnit() == TemperatureUnit.FAHRENHEIT
                ? fahrenheitToCelsius(reading.temperature())
                : reading.temperature();

        if (celsius < MIN_PLAUSIBLE_CELSIUS || celsius > MAX_PLAUSIBLE_CELSIUS) {
            return ValidationResult.quarantine(QuarantineReason.UNIT_FLIP_DETECTED);
        }
        return ValidationResult.pass();
    }

    public double toCelsius(double value, TemperatureUnit unit) {
        return unit == TemperatureUnit.FAHRENHEIT ? fahrenheitToCelsius(value) : value;
    }

    private double fahrenheitToCelsius(double f) {
        return (f - 32.0) * 5.0 / 9.0;
    }
}

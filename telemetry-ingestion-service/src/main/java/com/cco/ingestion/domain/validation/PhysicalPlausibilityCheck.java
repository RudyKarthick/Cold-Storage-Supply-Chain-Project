package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.Reading;
import org.springframework.stereotype.Component;

/**
 * Rejects readings that are thermodynamically or physically impossible (EC-SEN-03, SEC-DEV-04).
 */
@Component
public class PhysicalPlausibilityCheck {

    private static final double ABSOLUTE_ZERO_CELSIUS = -273.15;

    public ValidationResult check(Reading reading) {
        if (reading.temperature() < ABSOLUTE_ZERO_CELSIUS) {
            return ValidationResult.quarantine(QuarantineReason.NEGATIVE_KELVIN);
        }
        if (reading.relativeHumidity() < 0 || reading.relativeHumidity() > 100) {
            return ValidationResult.quarantine(QuarantineReason.HUMIDITY_OUT_OF_RANGE);
        }
        return ValidationResult.pass();
    }
}

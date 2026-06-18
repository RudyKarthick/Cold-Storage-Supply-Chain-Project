package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.Reading;
import org.springframework.stereotype.Component;

@Component
public class SchemaValidator {

    public ValidationResult validate(Reading reading) {
        if (reading == null) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        if (reading.deviceId() == null || reading.deviceId().isBlank()) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        if (reading.containerId() == null || reading.containerId().isBlank()) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        if (reading.deviceTimestamp() == null) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        if (reading.temperatureUnit() == null || reading.location() == null) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        if (reading.sequenceNumber() < 0) {
            return ValidationResult.quarantine(QuarantineReason.BAD_SCHEMA);
        }
        return ValidationResult.pass();
    }
}

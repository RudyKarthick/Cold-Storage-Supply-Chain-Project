package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;

import java.util.Optional;

public record ValidationResult(boolean passed, QuarantineReason reason) {

    public static ValidationResult pass() {
        return new ValidationResult(true, null);
    }

    public static ValidationResult quarantine(QuarantineReason reason) {
        return new ValidationResult(false, reason);
    }

    public Optional<QuarantineReason> failureReason() {
        return Optional.ofNullable(reason);
    }
}

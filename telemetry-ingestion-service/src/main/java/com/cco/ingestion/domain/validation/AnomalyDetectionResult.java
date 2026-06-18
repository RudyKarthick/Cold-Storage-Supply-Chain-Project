package com.cco.ingestion.domain.validation;

import com.cco.ingestion.domain.model.QuarantineReason;

public record AnomalyDetectionResult(boolean passed, QuarantineReason reason) {

    public static AnomalyDetectionResult pass() {
        return new AnomalyDetectionResult(true, null);
    }

    public static AnomalyDetectionResult quarantine(QuarantineReason reason) {
        return new AnomalyDetectionResult(false, reason);
    }
}

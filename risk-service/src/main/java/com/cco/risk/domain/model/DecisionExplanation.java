package com.cco.risk.domain.model;

import java.util.List;

public record DecisionExplanation(
        String summary,
        List<TriggeredThreshold> triggeredThresholds,
        List<ContributingMeasurement> contributingMeasurements,
        String confidenceSource,
        String fallbackSource,
        List<String> ruleIds
) {
    public record TriggeredThreshold(
            String ruleId,
            String name,
            Object observed,
            Object threshold,
            String operator,
            boolean triggered
    ) {
    }

    public record ContributingMeasurement(
            String name,
            Object value,
            String unit
    ) {
    }
}

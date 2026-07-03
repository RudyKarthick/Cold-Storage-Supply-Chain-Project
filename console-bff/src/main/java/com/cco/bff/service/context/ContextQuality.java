package com.cco.bff.service.context;

import java.util.List;

public record ContextQuality(
        double coverageScore,
        List<String> missingSections,
        String dataFreshness,
        boolean hasFixtureBackedContext,
        boolean hasProductionData,
        GroundingReadiness groundingReadiness
) {
    public ContextQuality {
        if (coverageScore < 0.0 || coverageScore > 1.0) {
            throw new IllegalArgumentException("coverage score must be between 0.0 and 1.0");
        }
        missingSections = List.copyOf(missingSections == null ? List.of() : missingSections);
        if (dataFreshness == null || dataFreshness.isBlank()) {
            throw new IllegalArgumentException("data freshness is required");
        }
        if (groundingReadiness == null) {
            throw new IllegalArgumentException("grounding readiness is required");
        }
    }
}

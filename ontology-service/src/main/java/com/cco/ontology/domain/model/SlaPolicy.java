package com.cco.ontology.domain.model;

public record SlaPolicy(
        String policyId,
        String name,
        double maxTransitHours,
        int maxTemperatureExcursionMinutes,
        boolean humanReviewRequired
) {
}

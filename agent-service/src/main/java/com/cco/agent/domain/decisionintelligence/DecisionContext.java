package com.cco.agent.domain.decisionintelligence;

import java.util.Objects;

public record DecisionContext(
        String contextId,
        String containerId,
        PredictionSummary predictionSummary,
        DomainContextSummary domainContextSummary,
        RiskStateSummary riskStateSummary,
        ShipmentContextSummary shipmentContextSummary,
        CommoditySensitivityLevel commoditySensitivity,
        OperationalConstraints operationalConstraints,
        GuardrailStatus guardrailStatus,
        boolean hitlRequired
) {
    public DecisionContext {
        requireText(contextId, "contextId");
        requireText(containerId, "containerId");
        Objects.requireNonNull(predictionSummary, "predictionSummary is required");
        Objects.requireNonNull(domainContextSummary, "domainContextSummary is required");
        Objects.requireNonNull(riskStateSummary, "riskStateSummary is required");
        Objects.requireNonNull(shipmentContextSummary, "shipmentContextSummary is required");
        Objects.requireNonNull(commoditySensitivity, "commoditySensitivity is required");
        Objects.requireNonNull(operationalConstraints, "operationalConstraints is required");
        Objects.requireNonNull(guardrailStatus, "guardrailStatus is required");
    }

    static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}

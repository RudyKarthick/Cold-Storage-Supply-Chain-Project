package com.cco.agent.domain.decisionintelligence;

import java.util.Objects;

public record DomainContextSummary(
        boolean contextAvailable,
        CustomerPriority customerPriority,
        boolean slaAtRisk,
        boolean highValueShipment,
        String summary
) {
    public DomainContextSummary {
        Objects.requireNonNull(customerPriority, "customerPriority is required");
        summary = summary == null || summary.isBlank() ? "No domain context summary provided." : summary;
    }
}

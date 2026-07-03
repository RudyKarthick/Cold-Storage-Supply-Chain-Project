package com.cco.agent.domain.decisionintelligence;

import java.util.List;

public record CostImpactEstimate(
        OperationalCostCategory operationalCost,
        BusinessImpactCategory businessImpact,
        List<String> factors
) {
    public CostImpactEstimate {
        if (operationalCost == null) {
            operationalCost = OperationalCostCategory.UNKNOWN;
        }
        if (businessImpact == null) {
            businessImpact = BusinessImpactCategory.UNKNOWN;
        }
        factors = List.copyOf(factors == null ? List.of() : factors);
    }
}

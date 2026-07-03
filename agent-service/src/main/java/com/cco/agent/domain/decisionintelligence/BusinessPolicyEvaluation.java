package com.cco.agent.domain.decisionintelligence;

import java.util.List;

public record BusinessPolicyEvaluation(
        List<BusinessPolicy> policies,
        CostImpactEstimate costImpactEstimate,
        boolean hitlRequired,
        boolean guardrailBlocked,
        List<String> factors,
        List<String> limitations
) {
    public BusinessPolicyEvaluation {
        policies = List.copyOf(policies == null ? List.of() : policies);
        costImpactEstimate = costImpactEstimate == null
                ? new CostImpactEstimate(OperationalCostCategory.UNKNOWN, BusinessImpactCategory.UNKNOWN, List.of())
                : costImpactEstimate;
        factors = List.copyOf(factors == null ? List.of() : factors);
        limitations = List.copyOf(limitations == null ? List.of() : limitations);
    }
}

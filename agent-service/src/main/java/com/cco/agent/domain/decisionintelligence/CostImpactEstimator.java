package com.cco.agent.domain.decisionintelligence;

import java.util.ArrayList;
import java.util.List;

public class CostImpactEstimator {

    public CostImpactEstimate estimate(DecisionContext context, RecommendationOption option) {
        List<String> factors = new ArrayList<>();
        BusinessImpactCategory impact = BusinessImpactCategory.LOW;

        if (context.riskStateSummary().severity() == RiskSeverity.CRITICAL
                || context.domainContextSummary().customerPriority() == CustomerPriority.CRITICAL
                || context.domainContextSummary().slaAtRisk()) {
            impact = BusinessImpactCategory.HIGH;
            factors.add("high business impact from critical risk, priority, or SLA exposure");
        } else if (context.riskStateSummary().severity() == RiskSeverity.WARNING
                || context.domainContextSummary().customerPriority() == CustomerPriority.HIGH
                || context.commoditySensitivity() == CommoditySensitivityLevel.HIGH) {
            impact = BusinessImpactCategory.MEDIUM;
            factors.add("medium business impact from warning risk, high priority, or sensitive commodity");
        } else {
            factors.add("low business impact based on available context");
        }

        if (context.commoditySensitivity() == CommoditySensitivityLevel.HIGH) {
            factors.add("sensitive commodity increases qualitative impact");
            if (impact == BusinessImpactCategory.LOW) {
                impact = BusinessImpactCategory.MEDIUM;
            }
        }

        return new CostImpactEstimate(option.operationalCostCategory(), impact, factors);
    }
}

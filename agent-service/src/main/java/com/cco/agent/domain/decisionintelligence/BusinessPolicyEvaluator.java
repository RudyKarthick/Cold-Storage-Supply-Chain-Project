package com.cco.agent.domain.decisionintelligence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessPolicyEvaluator {

    private final CostImpactEstimator costImpactEstimator;

    public BusinessPolicyEvaluator() {
        this(new CostImpactEstimator());
    }

    BusinessPolicyEvaluator(CostImpactEstimator costImpactEstimator) {
        this.costImpactEstimator = costImpactEstimator;
    }

    public BusinessPolicyEvaluation evaluate(DecisionContext context, RecommendationOption option) {
        List<BusinessPolicy> policies = new ArrayList<>();
        List<String> factors = new ArrayList<>();
        List<String> limitations = new ArrayList<>();

        if (context.domainContextSummary().customerPriority() == CustomerPriority.CRITICAL
                || context.domainContextSummary().customerPriority() == CustomerPriority.HIGH) {
            policies.add(new BusinessPolicy(
                    "customer-priority-urgency",
                    PolicyType.CUSTOMER_PRIORITY,
                    "customer:" + context.shipmentContextSummary().customerId(),
                    90,
                    "High-priority customers increase advisory response urgency.",
                    GuardrailStatus.ALLOWED,
                    false
            ));
            factors.add("business policy customer-priority-urgency");
        }

        if (context.domainContextSummary().slaAtRisk()) {
            policies.add(new BusinessPolicy(
                    "sla-urgency",
                    PolicyType.SLA_URGENCY,
                    "sla:" + context.shipmentContextSummary().slaPolicyId(),
                    85,
                    "SLA exposure increases ranking for timely operator-visible responses.",
                    GuardrailStatus.ALLOWED,
                    false
            ));
            factors.add("business policy sla-urgency");
        }

        if (context.commoditySensitivity() == CommoditySensitivityLevel.HIGH) {
            policies.add(new BusinessPolicy(
                    "commodity-sensitivity",
                    PolicyType.COMMODITY_SENSITIVITY,
                    "shipment:" + context.shipmentContextSummary().shipmentId(),
                    80,
                    "Sensitive commodities increase the benefit of early intervention review.",
                    GuardrailStatus.ALLOWED,
                    false
            ));
            factors.add("business policy commodity-sensitivity");
        }

        if (isPharmaContext(context)) {
            policies.add(new BusinessPolicy(
                    "pharma-hitl-required",
                    PolicyType.PHARMA_HITL,
                    "shipment:" + context.shipmentContextSummary().shipmentId(),
                    95,
                    "Pharmaceutical shipment context requires human-in-the-loop review.",
                    GuardrailStatus.REVIEW_REQUIRED,
                    true
            ));
            factors.add("business policy pharma-hitl-required");
        }

        if (context.operationalConstraints().laneDisruption()) {
            policies.add(new BusinessPolicy(
                    "weather-disruption-placeholder",
                    PolicyType.WEATHER_DISRUPTION_PLACEHOLDER,
                    "lane-or-route",
                    60,
                    "Weather or lane disruption is a placeholder policy signal until external feeds are integrated.",
                    GuardrailStatus.REVIEW_REQUIRED,
                    true
            ));
            limitations.add("weather/disruption policy is placeholder-only");
        }

        boolean guardrailBlocked = context.guardrailStatus() == GuardrailStatus.BLOCKED || option.blockedByGuardrail();
        if (guardrailBlocked) {
            policies.add(new BusinessPolicy(
                    "guardrail-blocking",
                    PolicyType.GUARDRAIL_BLOCKING,
                    "recommendation:" + option.optionId(),
                    100,
                    "Guardrail-blocked options remain non-executable and must be downgraded.",
                    GuardrailStatus.BLOCKED,
                    true
            ));
            limitations.add("business policy guardrail-blocking");
        }

        boolean hitlRequired = context.hitlRequired() || policies.stream().anyMatch(BusinessPolicy::hitlRequired);

        return new BusinessPolicyEvaluation(
                policies,
                costImpactEstimator.estimate(context, option),
                hitlRequired,
                guardrailBlocked,
                factors,
                limitations
        );
    }

    private boolean isPharmaContext(DecisionContext context) {
        String combined = String.join(" ",
                safe(context.domainContextSummary().summary()),
                safe(context.shipmentContextSummary().shipmentId()),
                safe(context.shipmentContextSummary().slaPolicyId())
        ).toLowerCase(Locale.ROOT);
        return combined.contains("pharma") || combined.contains("pharmaceutical");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}

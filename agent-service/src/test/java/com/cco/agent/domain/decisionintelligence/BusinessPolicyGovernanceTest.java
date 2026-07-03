package com.cco.agent.domain.decisionintelligence;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessPolicyGovernanceTest {

    private final BusinessPolicyEvaluator policyEvaluator = new BusinessPolicyEvaluator();
    private final DeterministicRecommendationScorer scorer = new DeterministicRecommendationScorer();

    @Test
    void pharmaShipmentRequiresHitl() {
        DecisionContext context = context(
                CustomerPriority.STANDARD,
                false,
                "Pharmaceutical cold-chain shipment.",
                "sla-pharma-controlled",
                CommoditySensitivityLevel.HIGH,
                GuardrailStatus.ALLOWED,
                false
        );
        RecommendationOption option = option("operator-review", OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        BusinessPolicyEvaluation evaluation = policyEvaluator.evaluate(context, option);
        RankedRecommendation recommendation = scorer.rank(context, List.of(option)).getFirst();

        assertThat(evaluation.hitlRequired()).isTrue();
        assertThat(evaluation.policies())
                .extracting(BusinessPolicy::policyType)
                .contains(PolicyType.PHARMA_HITL);
        assertThat(recommendation.ranking().rankingFactors())
                .contains("business policy pharma-hitl-required", "HITL required by business policy");
        assertThat(recommendation.explanation())
                .contains("HITL is required by context or policy");
    }

    @Test
    void highPriorityCustomerIncreasesUrgency() {
        RecommendationOption option = option("notify", OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        RankedRecommendation highPriority = scorer.rank(context(
                CustomerPriority.HIGH,
                false,
                "High-priority grocery customer.",
                "sla-standard",
                CommoditySensitivityLevel.MEDIUM,
                GuardrailStatus.ALLOWED,
                false
        ), List.of(option)).getFirst();
        RankedRecommendation lowPriority = scorer.rank(context(
                CustomerPriority.LOW,
                false,
                "Low-priority shipment.",
                "sla-standard",
                CommoditySensitivityLevel.MEDIUM,
                GuardrailStatus.ALLOWED,
                false
        ), List.of(option)).getFirst();

        assertThat(highPriority.ranking().score()).isGreaterThan(lowPriority.ranking().score());
        assertThat(highPriority.ranking().rankingFactors()).contains("business policy customer-priority-urgency");
    }

    @Test
    void slaRiskIncreasesRanking() {
        RecommendationOption option = option("escalate", OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        RankedRecommendation slaRisk = scorer.rank(context(
                CustomerPriority.STANDARD,
                true,
                "Standard customer with SLA risk.",
                "sla-expedited",
                CommoditySensitivityLevel.MEDIUM,
                GuardrailStatus.ALLOWED,
                false
        ), List.of(option)).getFirst();
        RankedRecommendation noSlaRisk = scorer.rank(context(
                CustomerPriority.STANDARD,
                false,
                "Standard customer without SLA risk.",
                "sla-standard",
                CommoditySensitivityLevel.MEDIUM,
                GuardrailStatus.ALLOWED,
                false
        ), List.of(option)).getFirst();

        assertThat(slaRisk.ranking().score()).isGreaterThan(noSlaRisk.ranking().score());
        assertThat(slaRisk.ranking().rankingFactors()).contains("business policy sla-urgency");
    }

    @Test
    void guardrailPolicyBlocksExecutionAndDowngradesOption() {
        DecisionContext context = context(
                CustomerPriority.HIGH,
                true,
                "High-priority shipment.",
                "sla-gold",
                CommoditySensitivityLevel.HIGH,
                GuardrailStatus.ALLOWED,
                true
        );
        RecommendationOption allowed = option("allowed", OperationalCostCategory.MEDIUM,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);
        RecommendationOption blocked = option("blocked", OperationalCostCategory.LOW,
                FeasibilityStatus.BLOCKED, GuardrailStatus.BLOCKED, true);

        List<RankedRecommendation> ranked = scorer.rank(context, List.of(blocked, allowed));
        RankedRecommendation blockedRecommendation = ranked.stream()
                .filter(item -> item.option().optionId().equals("blocked"))
                .findFirst()
                .orElseThrow();

        assertThat(ranked.getFirst().option().optionId()).isEqualTo("allowed");
        assertThat(blockedRecommendation.ranking().limitations())
                .contains("business policy guardrail-blocking", "policy evaluation marks option non-executable");
        assertThat(blockedRecommendation.explanation())
                .contains("Blocked or downgraded actions remain advisory and non-executable");
    }

    @Test
    void highCostOptionIsPenalized() {
        DecisionContext context = context(
                CustomerPriority.STANDARD,
                false,
                "Standard shipment.",
                "sla-standard",
                CommoditySensitivityLevel.LOW,
                GuardrailStatus.ALLOWED,
                false
        );
        RecommendationOption lowCost = option("low-cost", OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);
        RecommendationOption highCost = option("high-cost", OperationalCostCategory.HIGH,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        List<RankedRecommendation> ranked = scorer.rank(context, List.of(highCost, lowCost));

        assertThat(ranked.getFirst().option().optionId()).isEqualTo("low-cost");
        assertThat(ranked.stream()
                .filter(item -> item.option().optionId().equals("high-cost"))
                .findFirst()
                .orElseThrow()
                .ranking()
                .limitations()).contains("high operational cost");
    }

    @Test
    void explanationsIncludePolicyFactors() {
        RecommendationOption option = option("policy-option", OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        RankedRecommendation recommendation = scorer.rank(context(
                CustomerPriority.HIGH,
                true,
                "Pharmaceutical high-priority shipment.",
                "sla-pharma-expedited",
                CommoditySensitivityLevel.HIGH,
                GuardrailStatus.ALLOWED,
                false
        ), List.of(option)).getFirst();

        assertThat(recommendation.ranking().rankingFactors())
                .contains("business policy customer-priority-urgency",
                        "business policy sla-urgency",
                        "business policy commodity-sensitivity",
                        "business policy pharma-hitl-required");
        assertThat(recommendation.explanation()).contains("Business policies influenced this advisory rank");
    }

    private DecisionContext context(CustomerPriority customerPriority,
                                    boolean slaAtRisk,
                                    String domainSummary,
                                    String slaPolicyId,
                                    CommoditySensitivityLevel commoditySensitivity,
                                    GuardrailStatus contextGuardrail,
                                    boolean hitlRequired) {
        return new DecisionContext(
                "ctx-policy",
                "container-policy",
                new PredictionSummary(true, 0.82, 0.76, "Synthetic baseline prediction evidence."),
                new DomainContextSummary(true, customerPriority, slaAtRisk, false, domainSummary),
                new RiskStateSummary(RiskSeverity.WARNING, "Warning cold-chain risk."),
                new ShipmentContextSummary("shipment-policy", "customer-policy", slaPolicyId),
                commoditySensitivity,
                new OperationalConstraints(true, true, false, 0),
                contextGuardrail,
                hitlRequired
        );
    }

    private RecommendationOption option(String id,
                                        OperationalCostCategory cost,
                                        FeasibilityStatus feasibility,
                                        GuardrailStatus guardrail,
                                        boolean requiresApproval) {
        return new RecommendationOption(
                id,
                "ADVISORY_REVIEW",
                "Operator review",
                "Improve operator awareness and reduce exposure.",
                "Advisory review can reduce unresolved operational risk.",
                cost,
                feasibility,
                guardrail,
                requiresApproval,
                "Advisory option for policy-governed review.",
                true
        );
    }
}

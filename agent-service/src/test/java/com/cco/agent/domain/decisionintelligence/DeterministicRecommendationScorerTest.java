package com.cco.agent.domain.decisionintelligence;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeterministicRecommendationScorerTest {

    private final DeterministicRecommendationScorer scorer = new DeterministicRecommendationScorer();

    @Test
    void criticalHighPriorityShipmentRanksEscalationHigher() {
        DecisionContext context = criticalContext(true, true);
        RecommendationOption escalate = option("escalate", "ESCALATE_OPERATOR", "Escalate to operator",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);
        RecommendationOption monitor = option("monitor", "MONITOR_ONLY", "Continue monitoring",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, false);

        List<RankedRecommendation> ranked = scorer.rank(context, List.of(monitor, escalate));

        assertThat(ranked.getFirst().option().optionId()).isEqualTo("escalate");
        assertThat(ranked.getFirst().ranking().rankingFactors())
                .contains("critical risk state", "high customer priority", "SLA is at risk");
    }

    @Test
    void guardrailBlockedOptionIsRankedLowerAndMarkedBlocked() {
        DecisionContext context = criticalContext(true, true);
        RecommendationOption allowed = option("allowed", "ESCALATE_OPERATOR", "Escalate to operator",
                OperationalCostCategory.MEDIUM, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);
        RecommendationOption blocked = option("blocked", "REROUTE_REQUEST", "Request reroute",
                OperationalCostCategory.LOW, FeasibilityStatus.BLOCKED, GuardrailStatus.BLOCKED, true);

        List<RankedRecommendation> ranked = scorer.rank(context, List.of(blocked, allowed));

        assertThat(ranked.getFirst().option().optionId()).isEqualTo("allowed");
        RankedRecommendation blockedRecommendation = ranked.stream()
                .filter(item -> item.option().optionId().equals("blocked"))
                .findFirst()
                .orElseThrow();
        assertThat(blockedRecommendation.ranking().limitations())
                .contains("option is blocked", "guardrail blocks option", "guardrail block prevents executable recommendation");
        assertThat(blockedRecommendation.explanation()).contains("must not be treated as executable");
    }

    @Test
    void missingPredictionEvidenceProducesLowerConfidence() {
        RecommendationOption option = option("escalate", "ESCALATE_OPERATOR", "Escalate to operator",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        double withEvidence = scorer.rank(criticalContext(true, true), List.of(option)).getFirst().ranking().confidence();
        double withoutEvidence = scorer.rank(criticalContext(false, true), List.of(option)).getFirst().ranking().confidence();

        assertThat(withoutEvidence).isLessThan(withEvidence);
        assertThat(scorer.rank(criticalContext(false, true), List.of(option)).getFirst().ranking().limitations())
                .contains("prediction evidence is missing");
    }

    @Test
    void hitlRequiredContextIsSurfaced() {
        RecommendationOption approvalOption = option("approval", "ESCALATE_OPERATOR", "Escalate to operator",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        RankedRecommendation recommendation = scorer.rank(criticalContext(true, true), List.of(approvalOption)).getFirst();

        assertThat(recommendation.option().requiresHumanApproval()).isTrue();
        assertThat(recommendation.ranking().rankingFactors()).contains("HITL required by context");
        assertThat(recommendation.explanation()).contains("Human approval is required");
    }

    @Test
    void explanationsIncludeRankingFactorsAndAdvisoryStatus() {
        RecommendationOption option = option("notify", "NOTIFY_OPERATOR", "Notify operator",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true);

        RankedRecommendation recommendation = scorer.rank(criticalContext(true, true), List.of(option)).getFirst();

        assertThat(recommendation.explanation()).contains("Advisory ranking only; no action will be executed");
        assertThat(recommendation.explanation()).contains("Ranking factors:");
        assertThat(recommendation.ranking().rankingFactors()).isNotEmpty();
    }

    @Test
    void malformedDecisionContextIsRejected() {
        assertThatThrownBy(() -> new DecisionContext(
                "",
                "container-1",
                new PredictionSummary(true, 0.8, 0.8, "high"),
                new DomainContextSummary(true, CustomerPriority.HIGH, true, true, "domain"),
                new RiskStateSummary(RiskSeverity.CRITICAL, "critical"),
                new ShipmentContextSummary("shipment-1", "customer-1", "sla-1"),
                CommoditySensitivityLevel.HIGH,
                new OperationalConstraints(true, true, false, 0),
                GuardrailStatus.ALLOWED,
                true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("contextId is required");
    }

    @Test
    void recommendationCannotImplyExecution() {
        assertThatThrownBy(() -> option("execute", "EXECUTE_ACTION", "Execute carrier action",
                OperationalCostCategory.LOW, FeasibilityStatus.FEASIBLE, GuardrailStatus.ALLOWED, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not imply action execution");

        assertThatThrownBy(() -> new RecommendationOption(
                "not-advisory",
                "NOTIFY_OPERATOR",
                "Notify operator",
                "benefit",
                "rationale",
                OperationalCostCategory.LOW,
                FeasibilityStatus.FEASIBLE,
                GuardrailStatus.ALLOWED,
                true,
                "summary",
                false
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("advisoryOnly");
    }

    private DecisionContext criticalContext(boolean predictionEvidence, boolean hitlRequired) {
        return new DecisionContext(
                "ctx-1",
                "container-1",
                new PredictionSummary(predictionEvidence, predictionEvidence ? 0.83 : 0.0, predictionEvidence ? 0.78 : 0.0,
                        predictionEvidence ? "High SLA and temperature excursion probability." : "Prediction unavailable."),
                new DomainContextSummary(true, CustomerPriority.HIGH, true, true, "High-priority customer with SLA risk."),
                new RiskStateSummary(RiskSeverity.CRITICAL, "Temperature excursion and uncertainty breach."),
                new ShipmentContextSummary("shipment-1", "customer-1", "sla-gold"),
                CommoditySensitivityLevel.HIGH,
                new OperationalConstraints(true, true, false, predictionEvidence ? 0 : 2),
                GuardrailStatus.ALLOWED,
                hitlRequired
        );
    }

    private RecommendationOption option(String id,
                                        String actionType,
                                        String label,
                                        OperationalCostCategory cost,
                                        FeasibilityStatus feasibility,
                                        GuardrailStatus guardrail,
                                        boolean requiresApproval) {
        return new RecommendationOption(
                id,
                actionType,
                label,
                "Reduce cold-chain exposure.",
                "Addresses elevated risk with operator-supervised response.",
                cost,
                feasibility,
                guardrail,
                requiresApproval,
                "Advisory option for operator review.",
                true
        );
    }
}

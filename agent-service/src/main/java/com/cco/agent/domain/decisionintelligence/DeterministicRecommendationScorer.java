package com.cco.agent.domain.decisionintelligence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DeterministicRecommendationScorer {

    private final RecommendationExplanationBuilder explanationBuilder;
    private final BusinessPolicyEvaluator policyEvaluator;

    public DeterministicRecommendationScorer() {
        this(new RecommendationExplanationBuilder(), new BusinessPolicyEvaluator());
    }

    DeterministicRecommendationScorer(
            RecommendationExplanationBuilder explanationBuilder,
            BusinessPolicyEvaluator policyEvaluator
    ) {
        this.explanationBuilder = explanationBuilder;
        this.policyEvaluator = policyEvaluator;
    }

    public List<RankedRecommendation> rank(DecisionContext context, List<RecommendationOption> options) {
        validateContext(context);
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("at least one recommendation option is required");
        }

        List<ScoredOption> scored = new ArrayList<>();
        for (RecommendationOption option : options) {
            scored.add(score(context, option));
        }
        scored.sort(Comparator
                .comparingDouble(ScoredOption::score).reversed()
                .thenComparing(item -> item.option().optionId()));

        List<RankedRecommendation> ranked = new ArrayList<>();
        for (int index = 0; index < scored.size(); index++) {
            ScoredOption scoredOption = scored.get(index);
            RecommendationRanking ranking = new RecommendationRanking(
                    scoredOption.score(),
                    index + 1,
                    scoredOption.factors(),
                    scoredOption.confidence(),
                    scoredOption.limitations()
            );
            ranked.add(new RankedRecommendation(
                    scoredOption.option(),
                    ranking,
                    explanationBuilder.explain(context, scoredOption.option(), scoredOption.factors(), scoredOption.limitations())
            ));
        }
        return List.copyOf(ranked);
    }

    private ScoredOption score(DecisionContext context, RecommendationOption option) {
        List<String> factors = new ArrayList<>();
        List<String> limitations = new ArrayList<>();
        double score = 0.0;

        switch (context.riskStateSummary().severity()) {
            case CRITICAL -> {
                score += 35.0;
                factors.add("critical risk state");
            }
            case WARNING -> {
                score += 15.0;
                factors.add("warning risk state");
            }
            case SAFE -> factors.add("safe risk state");
            case UNKNOWN -> {
                score += 5.0;
                limitations.add("risk severity is unknown");
            }
        }

        switch (context.domainContextSummary().customerPriority()) {
            case CRITICAL -> {
                score += 30.0;
                factors.add("critical customer priority");
            }
            case HIGH -> {
                score += 20.0;
                factors.add("high customer priority");
            }
            case STANDARD -> score += 5.0;
            case LOW -> factors.add("low customer priority");
            case UNKNOWN -> limitations.add("customer priority is unknown");
        }

        if (context.domainContextSummary().slaAtRisk()) {
            score += 25.0;
            factors.add("SLA is at risk");
        }
        if (context.domainContextSummary().highValueShipment()) {
            score += 10.0;
            factors.add("high-value shipment context");
        }
        if (!context.domainContextSummary().contextAvailable()) {
            score -= 10.0;
            limitations.add("domain context is unavailable");
        }

        switch (context.commoditySensitivity()) {
            case HIGH -> {
                score += 15.0;
                factors.add("high commodity sensitivity");
            }
            case MEDIUM -> score += 7.0;
            case LOW -> factors.add("low commodity sensitivity");
            case UNKNOWN -> limitations.add("commodity sensitivity is unknown");
        }

        PredictionSummary prediction = context.predictionSummary();
        if (prediction.evidenceAvailable()) {
            if (prediction.maxPredictionScore() >= 0.70) {
                score += 15.0;
                factors.add("high prediction score");
            } else if (prediction.maxPredictionScore() >= 0.50) {
                score += 8.0;
                factors.add("moderate prediction score");
            }
            score += prediction.confidence() * 10.0;
            factors.add("prediction confidence " + round(prediction.confidence()));
        } else {
            score -= 15.0;
            limitations.add("prediction evidence is missing");
        }

        BusinessPolicyEvaluation policyEvaluation = policyEvaluator.evaluate(context, option);
        score += optionScore(option, factors, limitations);
        score += policyScore(policyEvaluation, option, factors, limitations);
        score += constraintScore(context.operationalConstraints(), factors, limitations);

        if (context.hitlRequired() || policyEvaluation.hitlRequired()) {
            factors.add(context.hitlRequired() ? "HITL required by context" : "HITL required by business policy");
            score += option.requiresHumanApproval() ? 5.0 : -10.0;
            if (!option.requiresHumanApproval()) {
                limitations.add("option does not surface required human approval");
            }
        }

        if (context.guardrailStatus() == GuardrailStatus.BLOCKED || option.guardrailStatus() == GuardrailStatus.BLOCKED) {
            score = Math.min(score, 25.0);
            limitations.add("guardrail block prevents executable recommendation");
        }

        double confidence = confidence(context, option, limitations);
        return new ScoredOption(option, clamp(score), confidence, List.copyOf(factors), List.copyOf(limitations));
    }

    private double policyScore(
            BusinessPolicyEvaluation policyEvaluation,
            RecommendationOption option,
            List<String> factors,
            List<String> limitations
    ) {
        double score = 0.0;
        factors.addAll(policyEvaluation.factors());
        limitations.addAll(policyEvaluation.limitations());
        factors.addAll(policyEvaluation.costImpactEstimate().factors());

        for (BusinessPolicy policy : policyEvaluation.policies()) {
            switch (policy.policyType()) {
                case CUSTOMER_PRIORITY -> score += 10.0;
                case SLA_URGENCY -> score += 12.0;
                case COMMODITY_SENSITIVITY -> score += 8.0;
                case PHARMA_HITL -> {
                    score += option.requiresHumanApproval() ? 8.0 : -15.0;
                    if (!option.requiresHumanApproval()) {
                        limitations.add("pharma policy requires HITL but option does not");
                    }
                }
                case WEATHER_DISRUPTION_PLACEHOLDER -> score -= 4.0;
                case GUARDRAIL_BLOCKING -> score -= 40.0;
            }
        }

        switch (policyEvaluation.costImpactEstimate().businessImpact()) {
            case HIGH -> {
                score += 10.0;
                factors.add("high business impact");
            }
            case MEDIUM -> {
                score += 5.0;
                factors.add("medium business impact");
            }
            case LOW -> factors.add("low business impact");
            case UNKNOWN -> limitations.add("business impact is unknown");
        }

        if (policyEvaluation.guardrailBlocked()) {
            limitations.add("policy evaluation marks option non-executable");
        }
        return score;
    }

    private double optionScore(RecommendationOption option, List<String> factors, List<String> limitations) {
        double score = 0.0;
        switch (option.feasibilityStatus()) {
            case FEASIBLE -> {
                score += 15.0;
                factors.add("option is feasible");
            }
            case PARTIAL -> limitations.add("option is partially feasible");
            case BLOCKED -> {
                score -= 50.0;
                limitations.add("option is blocked");
            }
            case UNKNOWN -> limitations.add("option feasibility is unknown");
        }
        switch (option.guardrailStatus()) {
            case ALLOWED -> {
                score += 10.0;
                factors.add("guardrails allow advisory option");
            }
            case REVIEW_REQUIRED -> {
                score -= 5.0;
                limitations.add("guardrail review is required");
            }
            case BLOCKED -> {
                score -= 50.0;
                limitations.add("guardrail blocks option");
            }
            case UNKNOWN -> limitations.add("guardrail status is unknown");
        }
        switch (option.operationalCostCategory()) {
            case LOW -> {
                score += 10.0;
                factors.add("low operational cost");
            }
            case MEDIUM -> factors.add("medium operational cost");
            case HIGH -> {
                score -= 10.0;
                limitations.add("high operational cost");
            }
            case UNKNOWN -> limitations.add("operational cost is unknown");
        }
        return score;
    }

    private double constraintScore(OperationalConstraints constraints, List<String> factors, List<String> limitations) {
        double score = 0.0;
        if (constraints.refrigerationCapacityAvailable()) {
            factors.add("refrigeration capacity available");
            score += 5.0;
        } else {
            limitations.add("refrigeration capacity unavailable or unknown");
            score -= 5.0;
        }
        if (constraints.operatorCapacityAvailable()) {
            factors.add("operator capacity available");
            score += 5.0;
        } else {
            limitations.add("operator capacity unavailable or unknown");
            score -= 5.0;
        }
        if (constraints.laneDisruption()) {
            limitations.add("lane disruption may limit response");
            score -= 5.0;
        }
        if (constraints.missingEvidenceCount() > 0) {
            limitations.add("missing evidence count " + constraints.missingEvidenceCount());
            score -= constraints.missingEvidenceCount() * 5.0;
        }
        return score;
    }

    private double confidence(DecisionContext context, RecommendationOption option, List<String> limitations) {
        double confidence = 0.25;
        if (context.predictionSummary().evidenceAvailable()) {
            confidence += context.predictionSummary().confidence() * 0.30;
        }
        if (context.domainContextSummary().contextAvailable()) {
            confidence += 0.15;
        }
        if (context.riskStateSummary().severity() != RiskSeverity.UNKNOWN) {
            confidence += 0.15;
        }
        if (!option.blockedByGuardrail()) {
            confidence += 0.15;
        }
        confidence -= Math.min(0.25, limitations.size() * 0.04);
        return Math.round(Math.max(0.05, Math.min(1.0, confidence)) * 1000.0) / 1000.0;
    }

    private void validateContext(DecisionContext context) {
        if (context == null) {
            throw new IllegalArgumentException("decision context is required");
        }
        if (context.hitlRequired() && context.guardrailStatus() == GuardrailStatus.BLOCKED) {
            // This is allowed as an input state; scorer must surface both conditions.
            return;
        }
    }

    private double clamp(double value) {
        return Math.round(Math.max(0.0, Math.min(100.0, value)) * 100.0) / 100.0;
    }

    private String round(double value) {
        return String.valueOf(Math.round(value * 100.0) / 100.0);
    }

    private record ScoredOption(
            RecommendationOption option,
            double score,
            double confidence,
            List<String> factors,
            List<String> limitations
    ) {
    }
}

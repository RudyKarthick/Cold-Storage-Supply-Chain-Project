package com.cco.agent.domain.decisionintelligence;

import java.util.Locale;
import java.util.Objects;

public record RecommendationOption(
        String optionId,
        String actionType,
        String actionLabel,
        String expectedBenefit,
        String riskReductionRationale,
        OperationalCostCategory operationalCostCategory,
        FeasibilityStatus feasibilityStatus,
        GuardrailStatus guardrailStatus,
        boolean requiresHumanApproval,
        String explanationSummary,
        boolean advisoryOnly
) {
    public RecommendationOption {
        DecisionContext.requireText(optionId, "optionId");
        DecisionContext.requireText(actionType, "actionType");
        DecisionContext.requireText(actionLabel, "actionLabel");
        expectedBenefit = expectedBenefit == null || expectedBenefit.isBlank() ? "Expected benefit not quantified." : expectedBenefit;
        riskReductionRationale = riskReductionRationale == null || riskReductionRationale.isBlank()
                ? "Risk reduction rationale not provided."
                : riskReductionRationale;
        Objects.requireNonNull(operationalCostCategory, "operationalCostCategory is required");
        Objects.requireNonNull(feasibilityStatus, "feasibilityStatus is required");
        Objects.requireNonNull(guardrailStatus, "guardrailStatus is required");
        explanationSummary = explanationSummary == null || explanationSummary.isBlank()
                ? "Advisory recommendation option only; no action will be executed."
                : explanationSummary;
        if (!advisoryOnly) {
            throw new IllegalArgumentException("recommendation options must be advisoryOnly");
        }
        if (impliesExecution(actionType) || impliesExecution(actionLabel)) {
            throw new IllegalArgumentException("recommendation option must not imply action execution");
        }
    }

    public boolean blockedByGuardrail() {
        return guardrailStatus == GuardrailStatus.BLOCKED || feasibilityStatus == FeasibilityStatus.BLOCKED;
    }

    private static boolean impliesExecution(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.contains("execute") || normalized.contains("executed");
    }
}

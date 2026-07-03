package com.cco.agent.domain.decisionintelligence;

import java.util.Objects;

public record BusinessPolicy(
        String policyId,
        PolicyType policyType,
        String appliesTo,
        int priority,
        String ruleSummary,
        GuardrailStatus guardrailEffect,
        boolean hitlRequired
) {
    public BusinessPolicy {
        DecisionContext.requireText(policyId, "policyId");
        Objects.requireNonNull(policyType, "policyType is required");
        appliesTo = appliesTo == null || appliesTo.isBlank() ? "decision-context" : appliesTo;
        if (priority < 1) {
            throw new IllegalArgumentException("priority must be positive");
        }
        ruleSummary = ruleSummary == null || ruleSummary.isBlank()
                ? "Business policy rule summary not provided."
                : ruleSummary;
        Objects.requireNonNull(guardrailEffect, "guardrailEffect is required");
    }
}

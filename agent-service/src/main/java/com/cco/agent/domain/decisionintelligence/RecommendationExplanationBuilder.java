package com.cco.agent.domain.decisionintelligence;

import java.util.List;

public class RecommendationExplanationBuilder {

    public String explain(DecisionContext context, RecommendationOption option, List<String> factors, List<String> limitations) {
        StringBuilder builder = new StringBuilder();
        builder.append("Advisory ranking only; no action will be executed. ");
        builder.append("Option '").append(option.actionLabel()).append("' was evaluated for container ")
                .append(context.containerId()).append(". ");
        builder.append("Risk state is ").append(context.riskStateSummary().severity()).append(". ");

        if (option.blockedByGuardrail()) {
            builder.append("The option is blocked or infeasible and must not be treated as executable. ");
        } else if (context.hitlRequired() || option.requiresHumanApproval()) {
            builder.append("Human approval is required before any future action path could proceed. ");
        }

        if (!factors.isEmpty()) {
            builder.append("Ranking factors: ").append(String.join("; ", factors)).append(". ");
        }
        if (factors.stream().anyMatch(factor -> factor.startsWith("business policy"))) {
            builder.append("Business policies influenced this advisory rank. ");
        }
        if (factors.stream().anyMatch(factor -> factor.contains("HITL required"))) {
            builder.append("HITL is required by context or policy before any future action path. ");
        }
        if (!limitations.isEmpty()) {
            builder.append("Limitations: ").append(String.join("; ", limitations)).append(". ");
        }
        if (limitations.stream().anyMatch(limitation -> limitation.contains("guardrail") || limitation.contains("non-executable"))) {
            builder.append("Blocked or downgraded actions remain advisory and non-executable. ");
        }
        return builder.toString().trim();
    }
}

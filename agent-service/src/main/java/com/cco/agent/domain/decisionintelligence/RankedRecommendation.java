package com.cco.agent.domain.decisionintelligence;

import java.util.Objects;

public record RankedRecommendation(
        RecommendationOption option,
        RecommendationRanking ranking,
        String explanation
) {
    public RankedRecommendation {
        Objects.requireNonNull(option, "option is required");
        Objects.requireNonNull(ranking, "ranking is required");
        explanation = explanation == null || explanation.isBlank()
                ? "Advisory ranking only; no action will be executed."
                : explanation;
    }
}

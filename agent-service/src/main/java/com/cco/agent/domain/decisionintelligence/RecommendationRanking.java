package com.cco.agent.domain.decisionintelligence;

import java.util.List;

public record RecommendationRanking(
        double score,
        int rank,
        List<String> rankingFactors,
        double confidence,
        List<String> limitations
) {
    public RecommendationRanking {
        if (score < 0.0 || score > 100.0) {
            throw new IllegalArgumentException("score must be between 0 and 100");
        }
        if (rank < 1) {
            throw new IllegalArgumentException("rank must be positive");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be between 0 and 1");
        }
        rankingFactors = List.copyOf(rankingFactors == null ? List.of() : rankingFactors);
        limitations = List.copyOf(limitations == null ? List.of() : limitations);
    }
}

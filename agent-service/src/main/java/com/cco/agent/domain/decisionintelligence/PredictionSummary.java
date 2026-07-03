package com.cco.agent.domain.decisionintelligence;

public record PredictionSummary(
        boolean evidenceAvailable,
        double maxPredictionScore,
        double confidence,
        String summary
) {
    public PredictionSummary {
        if (maxPredictionScore < 0.0 || maxPredictionScore > 1.0) {
            throw new IllegalArgumentException("maxPredictionScore must be between 0 and 1");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be between 0 and 1");
        }
        summary = summary == null || summary.isBlank() ? "No prediction summary provided." : summary;
    }
}

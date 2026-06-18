package com.cco.events.rul;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RulPrediction(
        @JsonAlias("prediction_id") String predictionId,
        @JsonAlias("batch_id") String batchId,
        @JsonAlias("container_id") String containerId,
        @JsonAlias("commodity_class") String commodityClass,
        @JsonAlias("point_estimate_hours") double pointEstimateHours,
        @JsonAlias("lower_bound_hours") double lowerBoundHours,
        @JsonAlias("upper_bound_hours") double upperBoundHours,
        double confidence,
        @JsonAlias("model_version") String modelVersion,
        @JsonAlias("predicted_at") Instant predictedAt,
        @JsonAlias("feature_snapshot") Map<String, Object> featureSnapshot,
        @JsonAlias("low_confidence_reason") String lowConfidenceReason,
        List<String> flags
) {
}

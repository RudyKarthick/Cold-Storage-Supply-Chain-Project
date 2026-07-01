package com.cco.bff.api.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public record AnalyticsSummaryView(
        long totalDecisions,
        Map<String, Long> decisionsByOutcome,
        Map<String, Long> decisionsBySource,
        long humanApprovalRequiredCount,
        JsonNode rulModelHealth,
        OntologyAnalyticsEnrichmentView ontologyEnrichment,
        String decisionAggregationScope
) {
}

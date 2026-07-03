package com.cco.bff.service.context;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class RuleBasedIntentClassifier {

    public CopilotIntent classify(JsonNode request) {
        if (request == null || !request.isObject()) {
            throw new IllegalArgumentException("context request must be a JSON object");
        }
        String query = request.path("query").asText("").toLowerCase(Locale.ROOT);

        if (hasText(request, "incidentId") || containsAny(query, "incident", "root cause", "investigate")) {
            return CopilotIntent.INCIDENT_INVESTIGATION;
        }
        if (hasText(request, "replayRunId") || hasText(request, "replaySnapshotId") || containsAny(query, "replay", "reproduce", "historical")) {
            return CopilotIntent.REPLAY_ANALYSIS;
        }
        if (request.has("predictionPayload") || containsAny(query, "predict", "probability", "forecast", "likely", "risk score")) {
            return CopilotIntent.PREDICTION_REQUEST;
        }
        if (request.has("recommendationPayload") || containsAny(query, "recommend", "next best action", "what should", "advise")) {
            return CopilotIntent.RECOMMENDATION_REQUEST;
        }
        if (hasText(request, "facilityId") || containsAny(query, "facility", "warehouse", "handoff")) {
            return CopilotIntent.FACILITY_INQUIRY;
        }
        if (hasText(request, "laneId") || hasText(request, "transportLaneId") || containsAny(query, "lane", "route")) {
            return CopilotIntent.LANE_INQUIRY;
        }
        if (hasText(request, "customerId") || containsAny(query, "customer", "account", "priority")) {
            return CopilotIntent.CUSTOMER_INQUIRY;
        }
        if (hasText(request, "shipmentId") || hasText(request, "containerId") || containsAny(query, "shipment", "container")) {
            return CopilotIntent.SHIPMENT_INQUIRY;
        }
        return CopilotIntent.GENERAL_KNOWLEDGE;
    }

    private static boolean hasText(JsonNode request, String field) {
        JsonNode value = request.path(field);
        return !value.isMissingNode() && !value.isNull() && !value.asText("").isBlank();
    }

    private static boolean containsAny(String query, String... terms) {
        for (String term : terms) {
            if (query.contains(term)) {
                return true;
            }
        }
        return false;
    }
}

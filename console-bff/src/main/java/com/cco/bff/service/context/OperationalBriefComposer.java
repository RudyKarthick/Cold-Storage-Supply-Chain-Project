package com.cco.bff.service.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class OperationalBriefComposer {

    private static final List<String> EVIDENCE_FIELDS = List.of(
            "shipmentId",
            "customerId",
            "incidentId",
            "replayRunId",
            "laneId",
            "transportLaneId",
            "facilityId",
            "replaySnapshotId",
            "predictionType",
            "recommendationId",
            "policyId"
    );
    private static final int MAX_EVIDENCE_ITEMS = 30;

    private final ObjectMapper objectMapper;

    public OperationalBriefComposer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public OperationalBriefResult compose(ContextBundle context) {
        ArrayNode evidence = objectMapper.createArrayNode();
        collectEvidence("prediction", context.prediction().data(), evidence);
        collectEvidence("decision", context.decision().data(), evidence);
        collectEvidence("domain", context.domain().data(), evidence);
        collectEvidence("digitalTwin", context.digitalTwin().data(), evidence);
        collectEvidence("replay", context.replay().data(), evidence);

        boolean available = hasUsefulContext(context) && evidence.size() > 0;
        ArrayNode warnings = warnings(context);
        ArrayNode limitations = limitations(context, available);

        ObjectNode brief = objectMapper.createObjectNode();
        brief.set(
                "situationSummary",
                section(
                        "Situation Summary",
                        available ? "AVAILABLE" : "LIMITED",
                        situationSummary(context, available),
                        evidenceLabels(evidence, "shipmentId", "customerId", "laneId", "facilityId")
                )
        );
        brief.set(
                "riskPredictionSummary",
                section(
                        "Risk / Prediction Summary",
                        context.prediction().status().name(),
                        context.prediction().status() == ContextStatus.AVAILABLE
                                ? "Prediction context is available for operator review."
                                : "No prediction context was available to the brief composer.",
                        evidenceLabels(evidence, "predictionType")
                )
        );
        brief.set(
                "decisionAdvisorySummary",
                section(
                        "Decision / Advisory Summary",
                        context.decision().status().name(),
                        context.decision().status() == ContextStatus.AVAILABLE
                                ? "Advisory decision context is available and remains non-mutating."
                                : "No advisory decision context was available to the brief composer.",
                        evidenceLabels(evidence, "recommendationId", "policyId")
                )
        );
        brief.set(
                "digitalTwinSummary",
                section(
                        "Digital Twin Summary",
                        context.digitalTwin().status().name(),
                        context.digitalTwin().status() == ContextStatus.AVAILABLE
                                ? "Digital Twin context is available for reference-only operational review."
                                : "No Digital Twin context was available to the brief composer.",
                        evidenceLabels(evidence, "shipmentId", "laneId", "facilityId", "replaySnapshotId")
                )
        );
        brief.set(
                "replayIncidentSummary",
                section(
                        "Replay / Incident Summary",
                        replayIncidentStatus(context),
                        replayIncidentSummary(context),
                        evidenceLabels(evidence, "incidentId", "replayRunId", "replaySnapshotId")
                )
        );
        brief.set("missingContext", objectMapper.valueToTree(context.missingContext()));
        brief.set("operatorReviewNotes", operatorReviewNotes(context, available));
        brief.set("limitations", limitations);

        return new OperationalBriefResult(available, brief, warnings, evidence, limitations);
    }

    private static boolean hasUsefulContext(ContextBundle context) {
        return context.prediction().status() == ContextStatus.AVAILABLE
                || context.decision().status() == ContextStatus.AVAILABLE
                || context.domain().status() == ContextStatus.AVAILABLE
                || context.digitalTwin().status() == ContextStatus.AVAILABLE
                || context.replay().status() == ContextStatus.AVAILABLE;
    }

    private static String situationSummary(ContextBundle context, boolean available) {
        if (!available) {
            return "No useful operational context was available beyond the operator question.";
        }
        return "Detected "
                + context.intent().name()
                + " with available read-only operational context. This brief is deterministic and separate from the Copilot answer.";
    }

    private static String replayIncidentStatus(ContextBundle context) {
        if (context.replay().status() == ContextStatus.AVAILABLE || context.domain().status() == ContextStatus.AVAILABLE) {
            return "AVAILABLE";
        }
        return context.replay().status().name();
    }

    private static String replayIncidentSummary(ContextBundle context) {
        if (context.replay().status() == ContextStatus.AVAILABLE) {
            return "Replay-linked incident context is available for reference-only review.";
        }
        if (context.domain().status() == ContextStatus.AVAILABLE) {
            return "Domain context may include incident references for operator review.";
        }
        return "No replay or incident context was available to the brief composer.";
    }

    private ObjectNode section(String title, String status, String summary, ArrayNode evidenceLabels) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("title", title);
        node.put("status", status);
        node.put("summary", summary);
        node.set("evidence", evidenceLabels);
        return node;
    }

    private ArrayNode operatorReviewNotes(ContextBundle context, boolean available) {
        ArrayNode notes = objectMapper.createArrayNode();
        if (available) {
            notes.add("Review the evidence references before using this brief in an operational discussion.");
        } else {
            notes.add("Provide shipment, customer, incident, replay, lane, facility, prediction, or advisory context identifiers to improve the brief.");
        }
        notes.add("Knowledge-service citations still determine whether the Copilot answer is grounded.");
        if (context.quality().hasFixtureBackedContext()) {
            notes.add("Fixture-backed context is reference data only and must not be presented as production customer data.");
        }
        return notes;
    }

    private ArrayNode limitations(ContextBundle context, boolean available) {
        ArrayNode limitations = objectMapper.createArrayNode();
        limitations.add("Deterministic template-based operational brief only; no LLM generation or prompt orchestration is used.");
        limitations.add("The brief does not change the knowledge-service answer and does not make uncited answers grounded.");
        limitations.add("The brief is read-only and does not mutate decisions, alerts, recommendations, replay data, or Digital Twin state.");
        if (!available) {
            limitations.add("Operational evidence was limited or unavailable for this request.");
        }
        if (context.quality().hasFixtureBackedContext()) {
            limitations.add("Some context is fixture-backed reference data with productionData=false.");
        }
        return limitations;
    }

    private ArrayNode warnings(ContextBundle context) {
        ArrayNode warnings = objectMapper.createArrayNode();
        Set<String> unique = new LinkedHashSet<>(context.warnings());
        if (context.quality().hasFixtureBackedContext()) {
            unique.add("Operational brief may include fixture-backed reference data only; it is not production customer data.");
        }
        if (!hasUsefulContext(context)) {
            unique.add("Operational brief unavailable because no useful operational context was retrieved.");
        }
        for (String warning : unique) {
            warnings.add(warning);
        }
        return warnings;
    }

    private ArrayNode evidenceLabels(ArrayNode evidence, String... labels) {
        Set<String> requested = Set.of(labels);
        ArrayNode values = objectMapper.createArrayNode();
        for (JsonNode item : evidence) {
            if (requested.contains(item.path("label").asText())) {
                values.add(item.path("label").asText() + ":" + item.path("value").asText());
            }
        }
        return values;
    }

    private void collectEvidence(String section, JsonNode data, ArrayNode evidence) {
        if (data == null || data.isNull() || evidence.size() >= MAX_EVIDENCE_ITEMS) {
            return;
        }
        if (data.isObject()) {
            for (String field : EVIDENCE_FIELDS) {
                JsonNode value = data.get(field);
                if (value != null && value.isValueNode() && !value.asText("").isBlank()) {
                    addEvidence(evidence, section, field, value.asText());
                    if (evidence.size() >= MAX_EVIDENCE_ITEMS) {
                        return;
                    }
                }
            }
        }
        if (data.isObject() || data.isArray()) {
            for (JsonNode child : data) {
                collectEvidence(section, child, evidence);
                if (evidence.size() >= MAX_EVIDENCE_ITEMS) {
                    return;
                }
            }
        }
    }

    private void addEvidence(ArrayNode evidence, String section, String label, String value) {
        for (JsonNode item : evidence) {
            if (item.path("section").asText().equals(section)
                    && item.path("label").asText().equals(label)
                    && item.path("value").asText().equals(value)) {
                return;
            }
        }
        ObjectNode node = objectMapper.createObjectNode();
        node.put("section", section);
        node.put("label", label);
        node.put("value", value);
        evidence.add(node);
    }

    public record OperationalBriefResult(
            boolean available,
            ObjectNode brief,
            ArrayNode warnings,
            ArrayNode evidence,
            ArrayNode limitations
    ) {
    }
}

package com.cco.bff.service.context;

import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RulClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CopilotContextIntelligenceEngine {

    private final OntologyClient ontologyClient;
    private final RulClient rulClient;
    private final AgentClient agentClient;
    private final RuleBasedIntentClassifier intentClassifier;
    private final ObjectMapper objectMapper;

    public CopilotContextIntelligenceEngine(
            OntologyClient ontologyClient,
            RulClient rulClient,
            AgentClient agentClient,
            RuleBasedIntentClassifier intentClassifier,
            ObjectMapper objectMapper
    ) {
        this.ontologyClient = ontologyClient;
        this.rulClient = rulClient;
        this.agentClient = agentClient;
        this.intentClassifier = intentClassifier;
        this.objectMapper = objectMapper;
    }

    public ContextBundle assemble(JsonNode request) {
        if (request == null || !request.isObject()) {
            throw new IllegalArgumentException("context request must be a JSON object");
        }
        Instant now = Instant.now();
        CopilotIntent intent = intentClassifier.classify(request);

        ContextSection knowledge = knowledgeContext(request, now);
        ContextSection prediction = predictionContext(request, now);
        ContextSection decision = decisionContext(request, now);
        ContextSection domain = domainContext(request, now);
        ContextSection digitalTwin = digitalTwinContext(request, now);
        ContextSection replay = replayContext(request, now);

        List<ContextSection> sections = List.of(knowledge, prediction, decision, domain, digitalTwin, replay);
        ContextQuality quality = quality(sections, knowledge);
        List<String> missing = missing(sections);
        List<String> warnings = warnings(sections);

        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("engine", "v3-copilot-context-intelligence");
        metadata.put("readOnly", "true");
        metadata.put("answerGenerationChanged", "false");
        metadata.put("llmOrchestration", "false");

        ContextBundle bundle = new ContextBundle(
                intent,
                knowledge,
                prediction,
                decision,
                domain,
                digitalTwin,
                replay,
                metadata,
                missing,
                warnings,
                quality,
                now
        );
        validate(bundle);
        return bundle;
    }

    private ContextSection knowledgeContext(JsonNode request, Instant now) {
        String query = request.path("query").asText("");
        if (query.isBlank()) {
            return ContextSection.unavailable("knowledge", "No operator question was provided for knowledge retrieval readiness.");
        }
        ObjectNode data = objectMapper.createObjectNode();
        data.put("query", query);
        data.put("readyForRetrieval", true);
        data.put("knowledgeServiceCalled", false);
        data.put("limitation", "Context engine does not call knowledge-service or generate answers.");
        return ContextSection.available("knowledge", data, now);
    }

    private ContextSection predictionContext(JsonNode request, Instant now) {
        JsonNode payload = request.path("predictionPayload");
        if (payload.isMissingNode() || payload.isNull()) {
            return ContextSection.notRequested("prediction");
        }
        return lookup("prediction", now, () -> rulClient.v3PredictionInfer(payload));
    }

    private ContextSection decisionContext(JsonNode request, Instant now) {
        JsonNode payload = request.path("recommendationPayload");
        if (payload.isMissingNode() || payload.isNull()) {
            return ContextSection.notRequested("decision");
        }
        return lookup("decision", now, () -> agentClient.v3Recommendations(payload));
    }

    private ContextSection domainContext(JsonNode request, Instant now) {
        ObjectNode data = objectMapper.createObjectNode();
        int requested = 0;
        int available = 0;
        requested += addLookup(data, "shipment", text(request, "shipmentId"), ontologyClient::v3ShipmentContext);
        available = data.size();
        requested += addLookup(data, "customer", text(request, "customerId"), ontologyClient::v3CustomerImpact);
        available = data.size();
        requested += addLookup(data, "incident", text(request, "incidentId"), ontologyClient::v3IncidentTimeline);
        available = data.size();

        if (requested == 0) {
            return ContextSection.notRequested("domain");
        }
        if (available == 0) {
            return ContextSection.unavailable("domain", "Requested domain context was unavailable.");
        }
        return ContextSection.available("domain", data, now);
    }

    private ContextSection digitalTwinContext(JsonNode request, Instant now) {
        ObjectNode data = objectMapper.createObjectNode();
        int requested = 0;
        int available = 0;
        requested += addLookup(data, "shipmentTwin", text(request, "shipmentId"), ontologyClient::v3DigitalTwinShipment);
        available = data.size();
        requested += addLookup(data, "shipmentTimeline", text(request, "shipmentId"), ontologyClient::v3DigitalTwinShipmentTimeline);
        available = data.size();
        requested += addLookup(data, "lane", firstText(request, "laneId", "transportLaneId"), ontologyClient::v3DigitalTwinLane);
        available = data.size();
        requested += addLookup(data, "replaySnapshot", text(request, "replaySnapshotId"), ontologyClient::v3DigitalTwinReplaySnapshot);
        available = data.size();

        if (requested == 0) {
            return ContextSection.notRequested("digitalTwin");
        }
        if (available == 0) {
            return ContextSection.unavailable("digitalTwin", "Requested Digital Twin context was unavailable.");
        }
        return ContextSection.available("digitalTwin", data, now);
    }

    private ContextSection replayContext(JsonNode request, Instant now) {
        String replayRunId = text(request, "replayRunId");
        if (replayRunId == null) {
            return ContextSection.notRequested("replay");
        }
        return lookup("replay", now, () -> ontologyClient.v3ReplayLinkedIncidentContext(replayRunId));
    }

    private ContextSection lookup(String name, Instant now, ContextLookup lookup) {
        try {
            JsonNode data = lookup.get();
            if (data == null || data.isNull()) {
                return ContextSection.unavailable(name, name + " context was unavailable.");
            }
            return ContextSection.available(name, data, now);
        } catch (RuntimeException ex) {
            return ContextSection.unavailable(name, name + " context service was unavailable.");
        }
    }

    private int addLookup(ObjectNode data, String outputName, String id, IdLookup lookup) {
        if (id == null) {
            return 0;
        }
        try {
            JsonNode result = lookup.get(id);
            if (result != null && !result.isNull()) {
                data.set(outputName, result);
            }
        } catch (RuntimeException ignored) {
            // Missing or unavailable context is represented in ContextQuality; never fail answer flow.
        }
        return 1;
    }

    private static ContextQuality quality(List<ContextSection> sections, ContextSection knowledge) {
        long requested = sections.stream().filter(section -> section.status() != ContextStatus.NOT_REQUESTED).count();
        long available = sections.stream().filter(section -> section.status() == ContextStatus.AVAILABLE).count();
        double coverage = requested == 0 ? 0.0 : (double) available / requested;
        List<String> missing = missing(sections);
        boolean fixtureBacked = sections.stream().anyMatch(ContextSection::fixtureBacked);
        boolean productionData = sections.stream().anyMatch(ContextSection::productionData);
        String freshness = available == 0 ? "UNKNOWN" : "CURRENT_REQUEST";
        GroundingReadiness readiness;
        if (knowledge.status() != ContextStatus.AVAILABLE) {
            readiness = GroundingReadiness.NOT_READY;
        } else if (coverage >= 0.5) {
            readiness = GroundingReadiness.READY;
        } else {
            readiness = GroundingReadiness.LIMITED;
        }
        return new ContextQuality(coverage, missing, freshness, fixtureBacked, productionData, readiness);
    }

    private static List<String> missing(List<ContextSection> sections) {
        List<String> missing = new ArrayList<>();
        for (ContextSection section : sections) {
            if (section.status() == ContextStatus.UNAVAILABLE || section.status() == ContextStatus.INVALID) {
                missing.add(section.name());
            }
        }
        return missing;
    }

    private static List<String> warnings(List<ContextSection> sections) {
        List<String> warnings = new ArrayList<>();
        for (ContextSection section : sections) {
            warnings.addAll(section.warnings());
        }
        return warnings.stream().distinct().toList();
    }

    private static String firstText(JsonNode request, String... fields) {
        for (String field : fields) {
            String value = text(request, field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String text(JsonNode request, String field) {
        JsonNode value = request.path(field);
        return value.isMissingNode() || value.isNull() || value.asText("").isBlank() ? null : value.asText();
    }

    private static void validate(ContextBundle bundle) {
        if (bundle.decision().status() == ContextStatus.AVAILABLE && bundle.decision().data().path("executable").asBoolean(false)) {
            throw new IllegalArgumentException("context bundle cannot mark advisory recommendations as executable");
        }
        if (bundle.quality().hasProductionData() && bundle.quality().hasFixtureBackedContext()) {
            throw new IllegalArgumentException("context bundle cannot mix fixture-backed and production data without an explicit boundary");
        }
    }

    @FunctionalInterface
    private interface ContextLookup {
        JsonNode get();
    }

    @FunctionalInterface
    private interface IdLookup {
        JsonNode get(String id);
    }
}

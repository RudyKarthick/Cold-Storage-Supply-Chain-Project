package com.cco.bff.api;

import com.cco.bff.clients.KnowledgeClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.service.context.ContextBundle;
import com.cco.bff.service.context.ContextSection;
import com.cco.bff.service.context.ContextStatus;
import com.cco.bff.service.context.CopilotContextIntelligenceEngine;
import com.cco.bff.service.context.OperationalBriefComposer;
import com.cco.bff.service.context.RuleBasedIntentClassifier;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.RulClient;
import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/copilot")
public class CopilotController {

    private final KnowledgeClient knowledgeClient;
    private final CopilotContextIntelligenceEngine contextEngine;
    private final OperationalBriefComposer operationalBriefComposer;
    private final ObjectMapper objectMapper;

    @Autowired
    public CopilotController(
            KnowledgeClient knowledgeClient,
            CopilotContextIntelligenceEngine contextEngine,
            OperationalBriefComposer operationalBriefComposer,
            ObjectMapper objectMapper
    ) {
        this.knowledgeClient = knowledgeClient;
        this.contextEngine = contextEngine;
        this.operationalBriefComposer = operationalBriefComposer;
        this.objectMapper = objectMapper;
    }

    public CopilotController(KnowledgeClient knowledgeClient, OntologyClient ontologyClient, ObjectMapper objectMapper) {
        this(
                knowledgeClient,
                new CopilotContextIntelligenceEngine(
                        ontologyClient,
                        new UnavailableRulClient(),
                        new UnavailableAgentClient(),
                        new RuleBasedIntentClassifier(),
                        objectMapper
                ),
                new OperationalBriefComposer(objectMapper),
                objectMapper
        );
    }

    @PostMapping("/ask")
    public JsonNode ask(@RequestBody JsonNode request) {
        ContextBundle context = contextEngine.assemble(request);
        JsonNode upstream = knowledgeClient.ask(knowledgeRequest(request));
        if (upstream instanceof ObjectNode objectNode) {
            enrich(objectNode, context);
            return objectNode;
        }
        ObjectNode wrapped = objectMapper.createObjectNode();
        wrapped.set("answer", upstream);
        enrich(wrapped, context);
        return wrapped;
    }

    private JsonNode knowledgeRequest(JsonNode request) {
        ObjectNode forwarded = objectMapper.createObjectNode();
        forwarded.put("query", request.path("query").asText());
        if (request.hasNonNull("topK")) {
            forwarded.put("topK", request.path("topK").asInt());
        }
        return forwarded;
    }

    private void enrich(ObjectNode response, ContextBundle context) {
        response.put("detectedIntent", context.intent().name());
        response.set("contextBundleSummary", contextBundleSummary(context));
        response.put("coverageScore", context.quality().coverageScore());
        response.set("missingContext", objectMapper.valueToTree(context.missingContext()));
        response.put("groundingReadiness", context.quality().groundingReadiness().name());
        response.set("fixtureMetadata", fixtureMetadata(context));
        response.set("contextWarnings", objectMapper.valueToTree(context.warnings()));
        response.set("contextEnrichment", contextEnrichment(context));
        OperationalBriefComposer.OperationalBriefResult brief = operationalBriefComposer.compose(context);
        response.set("operationalBrief", brief.brief());
        response.put("operationalBriefAvailable", brief.available());
        response.set("operationalBriefWarnings", brief.warnings());
        response.set("operationalBriefEvidence", brief.evidence());
        response.set("operationalBriefLimitations", brief.limitations());
    }

    private ObjectNode contextBundleSummary(ContextBundle context) {
        ObjectNode summary = objectMapper.createObjectNode();
        summary.set("knowledge", sectionSummary(context.knowledge()));
        summary.set("prediction", sectionSummary(context.prediction()));
        summary.set("decision", sectionSummary(context.decision()));
        summary.set("domain", sectionSummary(context.domain()));
        summary.set("digitalTwin", sectionSummary(context.digitalTwin()));
        summary.set("replay", sectionSummary(context.replay()));
        summary.set("metadata", objectMapper.valueToTree(context.metadata()));
        summary.put("assembledAt", context.assembledAt().toString());
        return summary;
    }

    private ObjectNode sectionSummary(ContextSection section) {
        ObjectNode summary = objectMapper.createObjectNode();
        summary.put("status", section.status().name());
        summary.put("fixtureBacked", section.fixtureBacked());
        summary.put("productionData", section.productionData());
        if (section.retrievedAt() != null) {
            summary.put("retrievedAt", section.retrievedAt().toString());
        }
        summary.set("missingContext", objectMapper.valueToTree(section.missingContext()));
        summary.set("warnings", objectMapper.valueToTree(section.warnings()));
        return summary;
    }

    private ObjectNode fixtureMetadata(ContextBundle context) {
        ObjectNode metadata = objectMapper.createObjectNode();
        metadata.put("fixtureBacked", context.quality().hasFixtureBackedContext());
        metadata.put("productionData", context.quality().hasProductionData());
        ArrayNode sources = objectMapper.createArrayNode();
        addSource(sources, context.domain());
        addSource(sources, context.digitalTwin());
        addSource(sources, context.replay());
        addSource(sources, context.prediction());
        addSource(sources, context.decision());
        metadata.set("sources", sources);
        metadata.put("warning", context.quality().hasFixtureBackedContext()
                ? "Operational context may include fixture-backed reference data only; it is not production customer data."
                : "No fixture-backed operational context was retrieved for this request.");
        return metadata;
    }

    private void addSource(ArrayNode sources, ContextSection section) {
        addSources(sources, section.data());
    }

    private void addSources(ArrayNode sources, JsonNode data) {
        if (data == null || data.isNull()) {
            return;
        }
        JsonNode source = data.path("metadata").path("source");
        if (!source.isMissingNode() && !source.isNull() && !source.asText("").isBlank()) {
            addSourceIfAbsent(sources, source.asText());
        }
        if (data.isObject() || data.isArray()) {
            for (JsonNode child : data) {
                addSources(sources, child);
            }
        }
    }

    private static void addSourceIfAbsent(ArrayNode sources, String sourceText) {
            for (JsonNode existing : sources) {
                if (existing.asText().equals(sourceText)) {
                    return;
                }
            }
            sources.add(sourceText);
    }

    private ObjectNode contextEnrichment(ContextBundle context) {
        int requested = requestedCount(context);
        int available = availableCount(context);
        ObjectNode node = objectMapper.createObjectNode();
        node.put("status", requested == 0 ? "NOT_PROVIDED" : status(requested, available));
        node.put("metadataStatus", requested == 0 ? "NOT_PROVIDED" : status(requested, available));
        node.put("requestedLookups", requested);
        node.put("availableLookups", available);
        node.set("metadata", contextBundleSummary(context));
        node.put("limitation", "Operational context is assembled by the BFF and shown beside the answer. It is not forwarded to knowledge-service and does not make uncited answers grounded.");
        return node;
    }

    private static int requestedCount(ContextBundle context) {
        return sectionRequested(context.knowledge())
                + sectionRequested(context.prediction())
                + sectionRequested(context.decision())
                + sectionRequested(context.domain())
                + sectionRequested(context.digitalTwin())
                + sectionRequested(context.replay());
    }

    private static int availableCount(ContextBundle context) {
        return sectionAvailable(context.knowledge())
                + sectionAvailable(context.prediction())
                + sectionAvailable(context.decision())
                + sectionAvailable(context.domain())
                + sectionAvailable(context.digitalTwin())
                + sectionAvailable(context.replay());
    }

    private static int sectionRequested(ContextSection section) {
        return section.status() == ContextStatus.NOT_REQUESTED ? 0 : 1;
    }

    private static int sectionAvailable(ContextSection section) {
        return section.status() == ContextStatus.AVAILABLE ? 1 : 0;
    }

    private static String status(int requested, int available) {
        if (available == 0) {
            return "UNAVAILABLE";
        }
        return available < requested ? "PARTIAL" : "AVAILABLE";
    }

    private static class UnavailableRulClient implements RulClient {
        @Override
        public JsonNode modelHealth() {
            throw new UnsupportedOperationException("RUL client unavailable in compatibility constructor");
        }
    }

    private static class UnavailableAgentClient implements AgentClient {
        @Override
        public AgentStatusView status() {
            throw new UnsupportedOperationException("Agent client unavailable in compatibility constructor");
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            throw new UnsupportedOperationException("Agent client unavailable in compatibility constructor");
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new UnsupportedOperationException("Agent client unavailable in compatibility constructor");
        }

        @Override
        public Object approve(String decisionId) {
            throw new UnsupportedOperationException("Agent client unavailable in compatibility constructor");
        }

        @Override
        public Object reject(String decisionId) {
            throw new UnsupportedOperationException("Agent client unavailable in compatibility constructor");
        }
    }
}

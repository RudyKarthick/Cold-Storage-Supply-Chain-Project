package com.cco.bff.api;

import com.cco.bff.clients.KnowledgeClient;
import com.cco.bff.clients.OntologyClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/copilot")
public class CopilotController {

    private static final boolean KNOWLEDGE_CONTEXT_SUPPORTED = false;

    private final KnowledgeClient knowledgeClient;
    private final OntologyClient ontologyClient;
    private final ObjectMapper objectMapper;

    public CopilotController(KnowledgeClient knowledgeClient, OntologyClient ontologyClient, ObjectMapper objectMapper) {
        this.knowledgeClient = knowledgeClient;
        this.ontologyClient = ontologyClient;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/ask")
    public JsonNode ask(@RequestBody JsonNode request) {
        ContextLookupResult context = lookupContext(request);
        JsonNode upstream = knowledgeClient.ask(knowledgeRequest(request));
        if (upstream instanceof ObjectNode objectNode) {
            objectNode.set("contextEnrichment", context.toJson(objectMapper));
            return objectNode;
        }
        ObjectNode wrapped = objectMapper.createObjectNode();
        wrapped.set("answer", upstream);
        wrapped.set("contextEnrichment", context.toJson(objectMapper));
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

    private ContextLookupResult lookupContext(JsonNode request) {
        ObjectNode metadata = objectMapper.createObjectNode();
        int requested = 0;
        int available = 0;
        Lookup container = lookup(request, "containerId", "container", ontologyClient::graph);
        requested += container.requested();
        available += add(metadata, container);
        Lookup customerPriority = lookup(request, "customerId", "customerPriority", ontologyClient::customerPriority);
        requested += customerPriority.requested();
        available += add(metadata, customerPriority);
        Lookup customerSla = lookup(request, "customerId", "customerSlaPolicy", ontologyClient::customerSlaPolicy);
        requested += customerSla.requested();
        available += add(metadata, customerSla);
        Lookup sla = lookup(request, "slaPolicyId", "slaPolicy", ontologyClient::slaPolicy);
        requested += sla.requested();
        available += add(metadata, sla);
        Lookup lane = lookup(request, firstPresent(request, "laneId", "transportLaneId"), "transportLane", ontologyClient::lane);
        requested += lane.requested();
        available += add(metadata, lane);
        Lookup facility = lookup(request, "facilityId", "facility", ontologyClient::facility);
        requested += facility.requested();
        available += add(metadata, facility);
        Lookup warehouse = lookup(request, "warehouseId", "warehouse", ontologyClient::warehouse);
        requested += warehouse.requested();
        available += add(metadata, warehouse);

        String metadataStatus;
        if (requested == 0) {
            metadataStatus = "NOT_PROVIDED";
        } else if (available == 0) {
            metadataStatus = "UNAVAILABLE";
        } else if (available < requested) {
            metadataStatus = "PARTIAL";
        } else {
            metadataStatus = "AVAILABLE";
        }
        String contextStatus = requested == 0
                ? "NOT_PROVIDED"
                : KNOWLEDGE_CONTEXT_SUPPORTED ? metadataStatus : "NOT_SUPPORTED_YET";
        String limitation = requested == 0
                ? "No optional ontology/business-rule context identifiers were provided."
                : "knowledge-service /ask accepts only query and topK, so BFF looked up metadata but did not forward structured context.";
        return new ContextLookupResult(contextStatus, metadataStatus, requested, available, metadata, limitation);
    }

    private Lookup lookup(JsonNode request, String field, String outputName, OntologyLookup lookup) {
        String value = field == null ? null : textOrNull(request, field);
        if (value == null) {
            return Lookup.notRequested(outputName);
        }
        return lookupValue(outputName, value, lookup);
    }

    private Lookup lookup(JsonNode request, FieldValue field, String outputName, OntologyLookup lookup) {
        if (field == null) {
            return Lookup.notRequested(outputName);
        }
        return lookupValue(outputName, field.value(), lookup);
    }

    private Lookup lookupValue(String outputName, String value, OntologyLookup lookup) {
        try {
            JsonNode metadata = lookup.lookup(value);
            return metadata == null || metadata.isNull()
                    ? Lookup.unavailable(outputName)
                    : Lookup.available(outputName, metadata);
        } catch (RuntimeException ex) {
            return Lookup.unavailable(outputName);
        }
    }

    private int add(ObjectNode metadata, Lookup lookup) {
        if (lookup.metadata() == null) {
            return 0;
        }
        metadata.set(lookup.outputName(), lookup.metadata());
        return 1;
    }

    private static FieldValue firstPresent(JsonNode request, String... fields) {
        for (String field : fields) {
            String value = textOrNull(request, field);
            if (value != null) {
                return new FieldValue(field, value);
            }
        }
        return null;
    }

    private static String textOrNull(JsonNode request, String field) {
        JsonNode value = request.path(field);
        if (value.isMissingNode() || value.isNull() || value.asText().isBlank()) {
            return null;
        }
        return value.asText();
    }

    private record ContextLookupResult(String status, String metadataStatus, int requestedLookups,
                                       int availableLookups, ObjectNode metadata, String limitation) {
        JsonNode toJson(ObjectMapper objectMapper) {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("status", status);
            node.put("metadataStatus", metadataStatus);
            node.put("requestedLookups", requestedLookups);
            node.put("availableLookups", availableLookups);
            node.set("metadata", metadata);
            node.put("limitation", limitation);
            return node;
        }
    }

    private record Lookup(String outputName, int requested, JsonNode metadata) {
        static Lookup notRequested(String outputName) {
            return new Lookup(outputName, 0, null);
        }

        static Lookup unavailable(String outputName) {
            return new Lookup(outputName, 1, null);
        }

        static Lookup available(String outputName, JsonNode metadata) {
            return new Lookup(outputName, 1, metadata);
        }
    }

    private record FieldValue(String field, String value) {
    }

    @FunctionalInterface
    private interface OntologyLookup {
        JsonNode lookup(String id);
    }
}

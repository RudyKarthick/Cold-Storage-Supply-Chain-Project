package com.cco.bff.api;

import com.cco.bff.clients.KnowledgeClient;
import com.cco.bff.clients.OntologyClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CopilotControllerTest {

    private final CapturingKnowledgeClient knowledgeClient = new CapturingKnowledgeClient();
    private final CapturingOntologyClient ontologyClient = new CapturingOntologyClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CopilotController controller = new CopilotController(knowledgeClient, ontologyClient, objectMapper);

    @Test
    void askPassesRequestToKnowledgeServiceAndReturnsAnswer() {
        JsonNode request = objectMapper.createObjectNode()
                .put("query", "What containers require action?")
                .put("topK", 3);

        JsonNode response = controller.ask(request);

        assertThat(knowledgeClient.request.path("query").asText()).isEqualTo("What containers require action?");
        assertThat(knowledgeClient.request.path("topK").asInt()).isEqualTo(3);
        assertThat(response.path("answer").asText()).isEqualTo("Use the cited SOP.");
        assertThat(response.path("citedChunks").get(0).path("citation").asText()).isEqualTo("sop.md#L1");
        assertThat(response.path("detectedIntent").asText()).isEqualTo("SHIPMENT_INQUIRY");
        assertThat(response.path("groundingReadiness").asText()).isEqualTo("READY");
        assertThat(response.path("contextEnrichment").path("status").asText()).isEqualTo("AVAILABLE");
        assertThat(response.path("operationalBriefAvailable").asBoolean()).isFalse();
        assertThat(response.path("operationalBrief").path("situationSummary").path("summary").asText())
                .contains("No useful operational context");
    }

    @Test
    void askPassesInsufficientContextResponsesWithoutSubstitution() {
        knowledgeClient.response = objectMapper.createObjectNode()
                .put("answer", "Insufficient context")
                .put("insufficientContext", true);

        JsonNode response = controller.ask(objectMapper.createObjectNode().put("query", "Unknown policy"));

        assertThat(response.path("insufficientContext").asBoolean()).isTrue();
        assertThat(response.path("answer").asText()).isEqualTo("Insufficient context");
    }

    @Test
    void askLooksUpOntologyContextButDoesNotForwardUnsupportedContextSchema() {
        JsonNode request = objectMapper.createObjectNode()
                .put("query", "What policy applies?")
                .put("topK", 3)
                .put("customerId", "customer-hospital-1")
                .put("transportLaneId", "lane-sfo-lax")
                .put("facilityId", "fac-sfo-cold-1")
                .put("warehouseId", "wh-sfo-chilled")
                .put("slaPolicyId", "sla-pharma-critical");

        JsonNode response = controller.ask(request);

        assertThat(knowledgeClient.request.has("customerId")).isFalse();
        assertThat(knowledgeClient.request.has("transportLaneId")).isFalse();
        assertThat(knowledgeClient.request.path("query").asText()).isEqualTo("What policy applies?");
        assertThat(response.path("detectedIntent").asText()).isEqualTo("FACILITY_INQUIRY");
        assertThat(response.path("coverageScore").asDouble()).isGreaterThan(0.0);
        assertThat(response.path("contextEnrichment").path("status").asText()).isEqualTo("AVAILABLE");
        assertThat(response.path("contextEnrichment").path("metadataStatus").asText()).isEqualTo("AVAILABLE");
        assertThat(response.path("contextBundleSummary").path("digitalTwin").path("status").asText()).isEqualTo("AVAILABLE");
        assertThat(response.path("fixtureMetadata").path("fixtureBacked").asBoolean()).isTrue();
        assertThat(response.path("operationalBriefAvailable").asBoolean()).isTrue();
        assertThat(response.path("operationalBrief").path("situationSummary").path("summary").asText())
                .contains("Detected FACILITY_INQUIRY");
        assertThat(response.path("operationalBrief").path("operatorReviewNotes").toString())
                .contains("Knowledge-service citations still determine");
        assertThat(response.path("operationalBriefEvidence").toString()).contains("customerId");
        assertThat(response.path("operationalBriefEvidence").toString()).contains("laneId");
        assertThat(response.path("operationalBriefWarnings").toString()).contains("fixture-backed reference data");
        assertThat(response.path("operationalBriefLimitations").toString()).contains("does not make uncited answers grounded");
        assertThat(ontologyClient.laneId).isEqualTo("lane-sfo-lax");
    }

    @Test
    void askReportsUnavailableContextWhenOntologyLookupFails() {
        ontologyClient.available = false;
        JsonNode request = objectMapper.createObjectNode()
                .put("query", "What policy applies?")
                .put("customerId", "customer-hospital-1");

        JsonNode response = controller.ask(request);

        assertThat(response.path("answer").asText()).isEqualTo("Use the cited SOP.");
        assertThat(response.path("contextEnrichment").path("status").asText()).isEqualTo("PARTIAL");
        assertThat(response.path("contextEnrichment").path("metadataStatus").asText()).isEqualTo("PARTIAL");
        assertThat(response.path("contextEnrichment").path("availableLookups").asInt()).isEqualTo(1);
        assertThat(response.path("missingContext")).isNotEmpty();
        assertThat(response.path("operationalBriefAvailable").asBoolean()).isFalse();
        assertThat(response.path("operationalBriefWarnings").toString()).contains("unavailable");
    }

    private static class CapturingKnowledgeClient implements KnowledgeClient {
        private final ObjectMapper objectMapper = new ObjectMapper();
        private JsonNode request;
        private JsonNode response = objectMapper.createObjectNode()
                .put("answer", "Use the cited SOP.")
                .set("citedChunks", objectMapper.createArrayNode()
                        .add(objectMapper.createObjectNode()
                                .put("chunkId", "chunk-1")
                                .put("sourceId", "sop")
                                .put("score", 0.91)
                                .put("citation", "sop.md#L1")));

        @Override
        public JsonNode ask(JsonNode request) {
            this.request = request;
            return response;
        }
    }

    private static class CapturingOntologyClient implements OntologyClient {
        private final ObjectMapper objectMapper = new ObjectMapper();
        private boolean available = true;
        private String laneId;

        @Override
        public JsonNode graph(String containerId) {
            return object("containerId", containerId);
        }

        @Override
        public JsonNode customerPriority(String customerId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return objectMapper.createObjectNode().put("customerId", customerId).put("priority", "CRITICAL");
        }

        @Override
        public JsonNode customerSlaPolicy(String customerId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return objectMapper.createObjectNode().put("policyId", "sla-pharma-critical");
        }

        @Override
        public JsonNode slaPolicy(String policyId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return object("policyId", policyId);
        }

        @Override
        public JsonNode lane(String laneId) {
            this.laneId = laneId;
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return objectMapper.createObjectNode().put("laneId", laneId).put("mode", "TRUCK");
        }

        @Override
        public JsonNode facility(String facilityId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return object("facilityId", facilityId);
        }

        @Override
        public JsonNode warehouse(String warehouseId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return object("warehouseId", warehouseId);
        }

        @Override
        public JsonNode v3CustomerImpact(String customerId) {
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return fixtureResponse("customerId", customerId);
        }

        @Override
        public JsonNode v3DigitalTwinLane(String laneId) {
            this.laneId = laneId;
            if (!available) {
                throw new IllegalStateException("ontology unavailable");
            }
            return fixtureResponse("laneId", laneId);
        }

        private JsonNode fixtureResponse(String field, String value) {
            var response = objectMapper.createObjectNode();
            response.set("metadata", objectMapper.createObjectNode()
                    .put("fixtureBacked", true)
                    .put("productionData", false)
                    .put("source", "docs/fixtures/v3")
                    .put("warning", "V3 domain context is fixture-backed reference data only."));
            response.set("data", object(field, value));
            return response;
        }

        private JsonNode object(String field, String value) {
            return objectMapper.createObjectNode().put(field, value);
        }
    }
}

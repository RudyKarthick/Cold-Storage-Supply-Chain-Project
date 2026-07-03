package com.cco.bff.contract;

import com.cco.bff.api.AgentController;
import com.cco.bff.api.AnalyticsController;
import com.cco.bff.api.CopilotController;
import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.KnowledgeClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RulClient;
import com.cco.bff.service.AnalyticsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConsoleBffContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void agentDecisionsResponseConformsToContractAndAllowsAdditiveFields() throws Exception {
        JsonNode contract = contract("agent-decisions.contract.json");
        AgentController controller = new AgentController(new FakeAgentClient(json("""
                {
                  "items": [
                    {
                      "decisionId": "decision-1",
                      "containerId": "container-1",
                      "outcome": "PROPOSED",
                      "source": "DETERMINISTIC",
                      "confidence": 0.82,
                      "reason": "Temperature excursion threshold crossed.",
                      "actionType": "WARN_OPERATOR",
                      "humanApprovalRequired": true,
                      "proposedAction": {"type": "WARN_OPERATOR"},
                      "guardrails": {"allowed": true},
                      "decidedAt": "2026-06-30T12:00:00Z",
                      "futureAdditiveField": "allowed"
                    },
                    {
                      "decisionId": "decision-2",
                      "containerId": "container-2",
                      "outcome": "SUPPRESSED",
                      "source": null,
                      "confidence": null,
                      "reason": null,
                      "actionType": null,
                      "humanApprovalRequired": false,
                      "proposedAction": null,
                      "guardrails": null,
                      "decidedAt": null
                    }
                  ],
                  "page": 0,
                  "size": 25,
                  "totalItems": 2,
                  "totalPages": 1,
                  "futurePageMetadata": {"allowed": true}
                }
                """)));

        JsonNode response = controller.decisions(new LinkedMultiValueMap<>());

        assertObjectShape(response, contract);
        assertArrayFields(response, contract.path("arrayFields"));
        assertNumericFields(response, contract.path("numericFields"));
        for (JsonNode item : response.path("items")) {
            assertFieldsPresent(item, contract.path("requiredItemFields"));
            assertNullableFieldsPresent(item, contract.path("nullableItemFields"));
            assertThat(item.path("futureAdditiveField").asText(null)).isIn("allowed", null);
        }
    }

    @Test
    void agentDecisionsUnavailableUpstreamDoesNotInventFallbackRows() {
        AgentController controller = new AgentController(new ThrowingAgentClient());

        assertThatThrownBy(() -> controller.decisions(new LinkedMultiValueMap<>()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("agent unavailable");
    }

    @Test
    void analyticsSummaryResponseConformsToContractAndDocumentsNullableFallbacks() throws Exception {
        JsonNode contract = contract("analytics-summary.contract.json");
        JsonNode modelHealth = json("""
                {
                  "model_loading_enabled": false,
                  "deterministic_fallback": {"active": true}
                }
                """);
        AnalyticsController controller = new AnalyticsController(new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {
                              "outcome": "PROPOSED",
                              "source": "DETERMINISTIC",
                              "humanApprovalRequired": true,
                              "customerId": "customer-hospital-1",
                              "laneId": "lane-sfo-lax"
                            },
                            {
                              "outcome": "SUPPRESSED",
                              "source": "GUARDRAIL",
                              "humanApprovalRequired": false
                            }
                          ],
                          "totalItems": 2
                        }
                        """)),
                () -> modelHealth,
                new FakeOntologyClient()
        ));

        JsonNode response = objectMapper.valueToTree(controller.summary());

        assertObjectShape(response, contract);
        assertNumericFields(response, contract.path("numericFields"));
        assertMapFields(response, contract.path("mapFields"));
        assertFieldsPresent(response.path("ontologyEnrichment"), contract.path("ontologyEnrichment").path("requiredFields"));
        assertMapFields(response.path("ontologyEnrichment"), contract.path("ontologyEnrichment").path("mapFields"));
        assertThat(response.path("decisionsByOutcome").path("PROPOSED").asLong()).isEqualTo(1);
        assertThat(response.path("decisionsBySource").path("DETERMINISTIC").asLong()).isEqualTo(1);
        assertThat(response.path("ontologyEnrichment").path("status").asText()).isEqualTo("AVAILABLE_DATA");
    }

    @Test
    void analyticsSummaryUnavailableUpstreamsReturnNullableAndEmptyDocumentedSections() throws Exception {
        JsonNode contract = contract("analytics-summary.contract.json");
        AnalyticsController controller = new AnalyticsController(new AnalyticsService(
                new FakeAgentClient(json("""
                        {
                          "items": [
                            {
                              "outcome": "PROPOSED",
                              "source": "DETERMINISTIC",
                              "humanApprovalRequired": false,
                              "customerId": "customer-hospital-1"
                            }
                          ],
                          "totalItems": 1
                        }
                        """)),
                () -> {
                    throw new IllegalStateException("rul unavailable");
                },
                new MissingOntologyClient()
        ));

        JsonNode response = objectMapper.valueToTree(controller.summary());

        assertObjectShape(response, contract);
        assertThat(response.get("rulModelHealth").isNull()).isTrue();
        assertThat(response.path("ontologyEnrichment").path("status").asText()).isEqualTo("NOT_AVAILABLE");
        assertThat(response.path("ontologyEnrichment").path("decisionsByCustomerPriority").isObject()).isTrue();
        assertThat(response.path("ontologyEnrichment").path("decisionsByCustomerPriority").size()).isZero();
    }

    @Test
    void copilotAskResponseConformsToContractWithoutForwardingUnsupportedContext() throws Exception {
        JsonNode contract = contract("copilot-ask.contract.json");
        CapturingKnowledgeClient knowledgeClient = new CapturingKnowledgeClient(json("""
                {
                  "answer": "Use the cited SOP.",
                  "citedChunks": [
                    {"chunkId": "chunk-1", "sourceId": "sop", "score": 0.91, "citation": "sop.md#L1"}
                  ],
                  "futureKnowledgeField": "allowed"
                }
                """));
        CopilotController controller = new CopilotController(knowledgeClient, new FakeOntologyClient(), objectMapper);

        JsonNode response = controller.ask(json("""
                {
                  "query": "What policy applies?",
                  "topK": 3,
                  "customerId": "customer-hospital-1",
                  "laneId": "lane-sfo-lax"
                }
                """));

        assertObjectShape(response, contract);
        assertArrayFields(response, contract.path("arrayFields"));
        assertFieldsPresent(response.path("contextEnrichment"), contract.path("contextEnrichment").path("requiredFields"));
        assertNumericFields(response.path("contextEnrichment"), contract.path("contextEnrichment").path("numericFields"));
        assertObjectFields(response.path("contextEnrichment"), contract.path("contextEnrichment").path("objectFields"));
        assertThat(response.path("answer").asText()).isEqualTo("Use the cited SOP.");
        assertThat(response.path("futureKnowledgeField").asText()).isEqualTo("allowed");
        assertThat(response.path("detectedIntent").asText()).isEqualTo("LANE_INQUIRY");
        assertThat(response.path("groundingReadiness").asText()).isEqualTo("READY");
        assertThat(response.path("contextEnrichment").path("status").asText()).isEqualTo("AVAILABLE");
        assertThat(response.path("operationalBriefAvailable").asBoolean()).isTrue();
        assertThat(response.path("operationalBriefEvidence").isArray()).isTrue();
        assertThat(response.path("operationalBriefLimitations").toString()).contains("does not make uncited answers grounded");
        assertThat(response.path("operationalBrief").has("executable")).isFalse();
        List<String> forwardedFields = new ArrayList<>();
        knowledgeClient.request.fieldNames().forEachRemaining(forwardedFields::add);
        assertThat(forwardedFields).containsExactlyInAnyOrder("query", "topK");
        assertThat(knowledgeClient.request.path("query").asText()).isEqualTo("What policy applies?");
    }

    @Test
    void copilotAskUnavailableOntologyReportsContextStatusWithoutInventingAnswer() throws Exception {
        CapturingKnowledgeClient knowledgeClient = new CapturingKnowledgeClient(json("""
                {
                  "insufficientContext": true
                }
                """));
        CopilotController controller = new CopilotController(knowledgeClient, new MissingOntologyClient(), objectMapper);

        JsonNode response = controller.ask(json("""
                {
                  "query": "Unknown policy?",
                  "customerId": "customer-hospital-1"
                }
                """));

        assertThat(response.has("answer")).isFalse();
        assertThat(response.path("insufficientContext").asBoolean()).isTrue();
        assertThat(response.path("contextEnrichment").path("metadataStatus").asText()).isEqualTo("PARTIAL");
        assertThat(response.path("contextEnrichment").path("availableLookups").asInt()).isEqualTo(1);
        assertThat(response.path("missingContext")).isNotEmpty();
    }

    private JsonNode contract(String name) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/contracts/" + name)) {
            assertThat(stream).as("contract fixture " + name).isNotNull();
            return objectMapper.readTree(stream);
        }
    }

    private JsonNode json(String content) throws IOException {
        return objectMapper.readTree(content);
    }

    private void assertObjectShape(JsonNode response, JsonNode contract) {
        assertFieldsPresent(response, contract.path("requiredTopLevelFields"));
        assertNullableFieldsPresent(response, contract.path("nullableTopLevelFields"));
        assertObjectFields(response, contract.path("requiredObjectFields"));
    }

    private static void assertFieldsPresent(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            assertThat(node.has(field.asText())).as("required field " + field.asText()).isTrue();
        }
    }

    private static void assertNullableFieldsPresent(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            assertThat(node.has(field.asText())).as("nullable field " + field.asText()).isTrue();
        }
    }

    private static void assertArrayFields(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            JsonNode value = node.path(field.asText());
            if (!value.isMissingNode()) {
                assertThat(value.isArray()).as("array field " + field.asText()).isTrue();
            }
        }
    }

    private static void assertNumericFields(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            assertThat(node.path(field.asText()).isNumber()).as("numeric field " + field.asText()).isTrue();
        }
    }

    private static void assertMapFields(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            JsonNode value = node.path(field.asText());
            assertThat(value.isObject()).as("map field " + field.asText()).isTrue();
            Iterator<Map.Entry<String, JsonNode>> entries = value.fields();
            while (entries.hasNext()) {
                Map.Entry<String, JsonNode> entry = entries.next();
                assertThat(entry.getValue().isNumber()).as("map value for " + entry.getKey()).isTrue();
            }
        }
    }

    private static void assertObjectFields(JsonNode node, JsonNode fields) {
        for (JsonNode field : fields) {
            assertThat(node.path(field.asText()).isObject()).as("object field " + field.asText()).isTrue();
        }
    }

    private static class FakeAgentClient implements AgentClient {
        private final JsonNode decisions;

        FakeAgentClient(JsonNode decisions) {
            this.decisions = decisions;
        }

        @Override
        public AgentStatusView status() {
            return new AgentStatusView(false, List.of());
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            return decisions;
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new AssertionError("unused");
        }

        @Override
        public Object approve(String decisionId) {
            throw new AssertionError("unused");
        }

        @Override
        public Object reject(String decisionId) {
            throw new AssertionError("unused");
        }
    }

    private static class ThrowingAgentClient extends FakeAgentClient {
        ThrowingAgentClient() {
            super(null);
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            throw new IllegalStateException("agent unavailable");
        }
    }

    private static class CapturingKnowledgeClient implements KnowledgeClient {
        private final JsonNode response;
        private JsonNode request;

        CapturingKnowledgeClient(JsonNode response) {
            this.response = response;
        }

        @Override
        public JsonNode ask(JsonNode request) {
            this.request = request;
            return response.deepCopy();
        }
    }

    private class FakeOntologyClient implements OntologyClient {
        @Override
        public JsonNode graph(String containerId) {
            return object("containerId", containerId);
        }

        @Override
        public JsonNode customerPriority(String customerId) {
            return objectMapper.createObjectNode().put("customerId", customerId).put("priority", "CRITICAL");
        }

        @Override
        public JsonNode customerSlaPolicy(String customerId) {
            return objectMapper.createObjectNode().put("policyId", "sla-pharma-critical").put("name", "Critical Pharma SLA");
        }

        @Override
        public JsonNode slaPolicy(String policyId) {
            return objectMapper.createObjectNode().put("policyId", policyId).put("name", "Critical Pharma SLA");
        }

        @Override
        public JsonNode lane(String laneId) {
            return objectMapper.createObjectNode().put("laneId", laneId).put("mode", "TRUCK");
        }

        @Override
        public JsonNode facility(String facilityId) {
            return object("facilityId", facilityId);
        }

        @Override
        public JsonNode warehouse(String warehouseId) {
            return object("warehouseId", warehouseId);
        }

        @Override
        public JsonNode v3CustomerImpact(String customerId) {
            return fixtureResponse("customerId", customerId);
        }

        @Override
        public JsonNode v3DigitalTwinLane(String laneId) {
            return fixtureResponse("laneId", laneId);
        }

        private ObjectNode object(String field, String value) {
            return objectMapper.createObjectNode().put(field, value);
        }

        private JsonNode fixtureResponse(String field, String value) {
            ObjectNode response = objectMapper.createObjectNode();
            response.set("metadata", objectMapper.createObjectNode()
                    .put("fixtureBacked", true)
                    .put("productionData", false)
                    .put("source", "docs/fixtures/v3")
                    .put("warning", "V3 domain context is fixture-backed reference data only."));
            response.set("data", object(field, value));
            return response;
        }
    }

    private static class MissingOntologyClient implements OntologyClient {
        @Override
        public JsonNode graph(String containerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode customerPriority(String customerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode customerSlaPolicy(String customerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode slaPolicy(String policyId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode lane(String laneId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode facility(String facilityId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode warehouse(String warehouseId) {
            throw new IllegalStateException("ontology unavailable");
        }
    }
}

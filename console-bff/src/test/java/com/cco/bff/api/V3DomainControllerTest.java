package com.cco.bff.api;

import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.OntologyServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class V3DomainControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FakeOntologyClient ontologyClient = new FakeOntologyClient(objectMapper);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3DomainController(ontologyClient, objectMapper))
                .build();
    }

    @Test
    void shipmentContextProxyPreservesFixtureMetadata() throws Exception {
        mockMvc.perform(get("/api/bff/v3/domain/shipments/{shipmentId}/context", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3"))
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.metadata.warning").value("V3 domain context is fixture-backed reference data only."))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"));
    }

    @Test
    void customerImpactProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/domain/customers/{customerId}/impact", "cust-biscayne-pharma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.customerId").value("cust-biscayne-pharma"));
    }

    @Test
    void incidentTimelineProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/domain/incidents/{incidentId}/timeline", "inc-hurricane-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.incidentId").value("inc-hurricane-pharma-001"));
    }

    @Test
    void replayLinkedIncidentProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/domain/replay-runs/{replayRunId}/incident-context",
                        "replay-v3-hurricane-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.replayRunId").value("replay-v3-hurricane-pharma-001"));
    }

    @Test
    void missingResource404IsPropagatedCleanly() throws Exception {
        ontologyClient.notFound = true;

        mockMvc.perform(get("/api/bff/v3/domain/shipments/{shipmentId}/context", "shp-missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("shipment_not_found"))
                .andExpect(jsonPath("$.message").value("No V3 fixture shipment found for id shp-missing"))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void ontologyUnavailableReturnsCleanUnavailableResponse() throws Exception {
        ontologyClient.unavailable = true;

        mockMvc.perform(get("/api/bff/v3/domain/customers/{customerId}/impact", "cust-biscayne-pharma"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("ontology_unavailable"))
                .andExpect(jsonPath("$.message").value("Ontology service V3 domain context is unavailable."))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3"))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void mutationEndpointIsNotExposed() throws Exception {
        mockMvc.perform(post("/api/bff/v3/domain/shipments/{shipmentId}/context", "shp-pharma-001"))
                .andExpect(status().isMethodNotAllowed());
    }

    private static final class FakeOntologyClient implements OntologyClient {
        private final ObjectMapper objectMapper;
        private boolean notFound;
        private boolean unavailable;

        private FakeOntologyClient(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        @Override
        public JsonNode graph(String containerId) {
            return objectMapper.createObjectNode();
        }

        @Override
        public JsonNode v3ShipmentContext(String shipmentId) {
            if (notFound) {
                throw new OntologyServiceException(HttpStatus.NOT_FOUND, error("shipment_not_found",
                        "No V3 fixture shipment found for id " + shipmentId));
            }
            if (unavailable) {
                throw new IllegalStateException("ontology unavailable");
            }
            return response("shipmentId", shipmentId);
        }

        @Override
        public JsonNode v3CustomerImpact(String customerId) {
            if (unavailable) {
                throw new IllegalStateException("ontology unavailable");
            }
            return response("customerId", customerId);
        }

        @Override
        public JsonNode v3IncidentTimeline(String incidentId) {
            return response("incidentId", incidentId);
        }

        @Override
        public JsonNode v3ReplayLinkedIncidentContext(String replayRunId) {
            return response("replayRunId", replayRunId);
        }

        private JsonNode response(String field, String value) {
            ObjectNode response = objectMapper.createObjectNode();
            response.set("metadata", metadata());
            response.set("data", objectMapper.createObjectNode().put(field, value));
            return response;
        }

        private JsonNode error(String error, String message) {
            ObjectNode response = objectMapper.createObjectNode()
                    .put("error", error)
                    .put("message", message);
            response.set("metadata", metadata());
            return response;
        }

        private JsonNode metadata() {
            return objectMapper.createObjectNode()
                    .put("fixtureBacked", true)
                    .put("source", "docs/fixtures/v3")
                    .put("productionData", false)
                    .put("warning", "V3 domain context is fixture-backed reference data only.");
        }
    }
}

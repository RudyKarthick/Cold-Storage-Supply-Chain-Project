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

class V3DigitalTwinControllerTest {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FakeOntologyClient ontologyClient = new FakeOntologyClient(objectMapper);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3DigitalTwinController(ontologyClient, objectMapper))
                .build();
    }

    @Test
    void shipmentTwinProxyPreservesFixtureMetadata() throws Exception {
        mockMvc.perform(get("/api/bff/v3/digital-twin/shipments/{shipmentId}", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3/digital-twin"))
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.metadata.warning").value("V3 digital twin context is fixture-backed reference data only."))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"));
    }

    @Test
    void timelineProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/digital-twin/shipments/{shipmentId}/timeline", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"));
    }

    @Test
    void laneProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/digital-twin/lanes/{laneId}", "lane-mia-air-doral-pharma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.data.laneId").value("lane-mia-air-doral-pharma"));
    }

    @Test
    void replaySnapshotProxySuccess() throws Exception {
        mockMvc.perform(get("/api/bff/v3/digital-twin/replay-snapshots/{replaySnapshotId}",
                        "twin-replay-snapshot-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.replaySnapshotId").value("twin-replay-snapshot-pharma-001"));
    }

    @Test
    void missingResource404IsPropagatedCleanly() throws Exception {
        ontologyClient.notFound = true;

        mockMvc.perform(get("/api/bff/v3/digital-twin/shipments/{shipmentId}", "missing-shipment"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("shipment_twin_not_found"))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void ontologyUnavailableReturnsCleanUnavailableResponse() throws Exception {
        ontologyClient.unavailable = true;

        mockMvc.perform(get("/api/bff/v3/digital-twin/lanes/{laneId}", "lane-mia-air-doral-pharma"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("ontology_unavailable"))
                .andExpect(jsonPath("$.message").value("Ontology service V3 digital twin context is unavailable."))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3/digital-twin"))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void mutationEndpointIsNotExposed() throws Exception {
        mockMvc.perform(post("/api/bff/v3/digital-twin/shipments/{shipmentId}", "shp-pharma-001"))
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
        public JsonNode v3DigitalTwinShipment(String shipmentId) {
            if (notFound) {
                throw new OntologyServiceException(HttpStatus.NOT_FOUND,
                        error("shipment_twin_not_found", "No V3 digital twin fixture shipment found for id " + shipmentId));
            }
            if (unavailable) {
                throw new IllegalStateException("ontology unavailable");
            }
            return response("shipmentId", shipmentId);
        }

        @Override
        public JsonNode v3DigitalTwinShipmentTimeline(String shipmentId) {
            return response("shipmentId", shipmentId);
        }

        @Override
        public JsonNode v3DigitalTwinLane(String laneId) {
            if (unavailable) {
                throw new IllegalStateException("ontology unavailable");
            }
            return response("laneId", laneId);
        }

        @Override
        public JsonNode v3DigitalTwinReplaySnapshot(String replaySnapshotId) {
            return response("replaySnapshotId", replaySnapshotId);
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
                    .put("source", "docs/fixtures/v3/digital-twin")
                    .put("productionData", false)
                    .put("warning", "V3 digital twin context is fixture-backed reference data only.");
        }
    }
}

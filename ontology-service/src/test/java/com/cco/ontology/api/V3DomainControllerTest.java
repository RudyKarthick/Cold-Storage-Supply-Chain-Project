package com.cco.ontology.api;

import com.cco.ontology.domain.service.V3DomainGraphService;
import com.cco.ontology.fixture.V3DomainFixtureLoader;
import com.cco.ontology.fixture.V3DomainFixtureValidator;
import com.cco.ontology.fixture.V3DomainGraph;
import com.cco.ontology.fixture.V3DomainGraphLoader;
import com.cco.ontology.fixture.V3FixtureSourceMetadata;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class V3DomainControllerTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        V3DomainGraph graph = new V3DomainGraphLoader(new V3DomainFixtureValidator())
                .loadValidated(new V3DomainFixtureLoader().load(docsFixturePath()), V3FixtureSourceMetadata.docsFixtures());
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3DomainController(new V3DomainGraphService(graph)))
                .build();
    }

    @Test
    void shipmentContextReturnsFixtureBackedContext() throws Exception {
        mockMvc.perform(get("/v3/domain/shipments/{shipmentId}/context", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3"))
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.metadata.warning").value("V3 domain context is fixture-backed reference data only."))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"))
                .andExpect(jsonPath("$.data.customer.customerId").value("cust-biscayne-pharma"))
                .andExpect(jsonPath("$.data.slaPolicy.slaPolicyId").value("sla-pharma-critical"))
                .andExpect(jsonPath("$.data.commodities[0].commodityId").value("cmd-pharma-vaccine"))
                .andExpect(jsonPath("$.data.lane.laneId").value("lane-mia-air-doral-pharma"))
                .andExpect(jsonPath("$.data.carrier.carrierId").value("car-everglades-coldline"))
                .andExpect(jsonPath("$.data.containerIds[0]").value("container-v3-pharma-001"));
    }

    @Test
    void customerImpactReturnsFixtureBackedImpact() throws Exception {
        mockMvc.perform(get("/v3/domain/customers/{customerId}/impact", "cust-biscayne-pharma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.customerId").value("cust-biscayne-pharma"))
                .andExpect(jsonPath("$.data.customer.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.shipments[0].shipmentId").value("shp-pharma-001"))
                .andExpect(jsonPath("$.data.openIncidents[0].incidentId").value("inc-hurricane-pharma-001"))
                .andExpect(jsonPath("$.data.impactSummary.shipmentCount").value(1))
                .andExpect(jsonPath("$.data.impactSummary.criticalIncidentCount").value(1));
    }

    @Test
    void incidentTimelineReturnsFixtureBackedTimeline() throws Exception {
        mockMvc.perform(get("/v3/domain/incidents/{incidentId}/timeline", "inc-hurricane-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.incidentId").value("inc-hurricane-pharma-001"))
                .andExpect(jsonPath("$.data.shipment.shipmentId").value("shp-pharma-001"))
                .andExpect(jsonPath("$.data.timeline[0].type").value("INCIDENT_OPENED"))
                .andExpect(jsonPath("$.data.replayRuns[0].replayRunId").value("replay-v3-hurricane-pharma-001"));
    }

    @Test
    void replayLinkedIncidentContextReturnsFixtureBackedContext() throws Exception {
        mockMvc.perform(get("/v3/domain/replay-runs/{replayRunId}/incident-context",
                        "replay-v3-hurricane-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.replayRunId").value("replay-v3-hurricane-pharma-001"))
                .andExpect(jsonPath("$.data.fixtureOnly").value(true))
                .andExpect(jsonPath("$.data.incident.incidentId").value("inc-hurricane-pharma-001"))
                .andExpect(jsonPath("$.data.shipmentContext.shipmentId").value("shp-pharma-001"));
    }

    @Test
    void missingShipmentReturnsClean404() throws Exception {
        mockMvc.perform(get("/v3/domain/shipments/{shipmentId}/context", "shp-missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("shipment_not_found"))
                .andExpect(jsonPath("$.message").value("No V3 fixture shipment found for id shp-missing"))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void mutationEndpointIsNotAllowed() throws Exception {
        mockMvc.perform(post("/v3/domain/shipments/{shipmentId}/context", "shp-pharma-001"))
                .andExpect(status().isMethodNotAllowed());
    }

    private Path docsFixturePath() {
        Path cwd = Path.of("").toAbsolutePath();
        List<Path> candidates = List.of(
                cwd.resolve("docs/fixtures/v3"),
                cwd.resolve("../docs/fixtures/v3")
        );
        return candidates.stream()
                .filter(Files::isDirectory)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not locate docs/fixtures/v3 from " + cwd));
    }
}

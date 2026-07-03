package com.cco.ontology.api;

import com.cco.ontology.domain.service.V3DigitalTwinService;
import com.cco.ontology.fixture.V3DigitalTwinFixtureLoader;
import com.cco.ontology.fixture.V3DigitalTwinFixtureValidator;
import com.cco.ontology.fixture.V3DigitalTwinGraph;
import com.cco.ontology.fixture.V3DigitalTwinGraphLoader;
import com.cco.ontology.fixture.V3DomainFixtureLoader;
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

class V3DigitalTwinControllerTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        V3DigitalTwinGraph graph = new V3DigitalTwinGraphLoader(new V3DigitalTwinFixtureValidator())
                .loadValidated(new V3DigitalTwinFixtureLoader().load(docsFixturePath().resolve("digital-twin")),
                        new V3DomainFixtureLoader().load(docsFixturePath()));
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V3DigitalTwinController(new V3DigitalTwinService(graph)))
                .build();
    }

    @Test
    void shipmentTwinReturnsFixtureBackedContext() throws Exception {
        mockMvc.perform(get("/v3/digital-twin/shipments/{shipmentId}", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.source").value("docs/fixtures/v3/digital-twin"))
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.metadata.warning").value("V3 digital twin context is fixture-backed reference data only."))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"))
                .andExpect(jsonPath("$.data.shipmentTwins[0].twinId").value("twin-current-shp-pharma-001"))
                .andExpect(jsonPath("$.data.containerTwins[0].containerId").value("container-v3-pharma-001"))
                .andExpect(jsonPath("$.data.predictedStates[0].productionData").value(false));
    }

    @Test
    void shipmentTimelineReturnsOrderedEvents() throws Exception {
        mockMvc.perform(get("/v3/digital-twin/shipments/{shipmentId}/timeline", "shp-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.shipmentId").value("shp-pharma-001"))
                .andExpect(jsonPath("$.data.timeline[0].eventId").value("twin-event-pharma-001"))
                .andExpect(jsonPath("$.data.historyMutated").value(false));
    }

    @Test
    void laneTwinReturnsRouteSegments() throws Exception {
        mockMvc.perform(get("/v3/digital-twin/lanes/{laneId}", "lane-mia-air-doral-pharma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.productionData").value(false))
                .andExpect(jsonPath("$.data.laneId").value("lane-mia-air-doral-pharma"))
                .andExpect(jsonPath("$.data.routeSegments[0].segmentId").value("seg-mia-doral-001"));
    }

    @Test
    void replaySnapshotReturnsComparisonContext() throws Exception {
        mockMvc.perform(get("/v3/digital-twin/replay-snapshots/{replaySnapshotId}",
                        "twin-replay-snapshot-pharma-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.data.replaySnapshotId").value("twin-replay-snapshot-pharma-001"))
                .andExpect(jsonPath("$.data.historyMutated").value(false))
                .andExpect(jsonPath("$.data.payloadSchemaChanged").value(false));
    }

    @Test
    void missingShipmentReturnsClean404() throws Exception {
        mockMvc.perform(get("/v3/digital-twin/shipments/{shipmentId}", "missing-shipment"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("shipment_twin_not_found"))
                .andExpect(jsonPath("$.metadata.fixtureBacked").value(true))
                .andExpect(jsonPath("$.metadata.productionData").value(false));
    }

    @Test
    void mutationEndpointIsNotAllowed() throws Exception {
        mockMvc.perform(post("/v3/digital-twin/shipments/{shipmentId}", "shp-pharma-001"))
                .andExpect(status().isMethodNotAllowed());
    }

    private Path docsFixturePath() {
        Path cwd = Path.of("").toAbsolutePath();
        List<Path> candidates = List.of(cwd.resolve("docs/fixtures/v3"), cwd.resolve("../docs/fixtures/v3"));
        return candidates.stream()
                .filter(Files::isDirectory)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not locate docs/fixtures/v3 from " + cwd));
    }
}

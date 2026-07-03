package com.cco.ontology.fixture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class V3DomainGraphLoaderTest {
    private final V3DomainFixtureLoader fixtureLoader = new V3DomainFixtureLoader();
    private final V3DomainGraphLoader graphLoader = new V3DomainGraphLoader(new V3DomainFixtureValidator());

    @Test
    void validFixturesLoadIntoReadOnlyGraph() {
        V3DomainGraph graph = loadDocsGraph();

        assertThat(graph.findCustomer("cust-biscayne-pharma")).isPresent();
        assertThat(graph.findShipment("shp-pharma-001")).isPresent();
        assertThat(graph.findCommodity("cmd-pharma-vaccine")).isPresent();
        assertThat(graph.findSlaPolicy("sla-pharma-critical")).isPresent();
        assertThat(graph.findLane("lane-mia-air-doral-pharma")).isPresent();
        assertThat(graph.findFacility("fac-mia-air-cargo")).isPresent();
        assertThat(graph.findWarehouse("wh-doral-pharma-zone-a")).isPresent();
        assertThat(graph.findCarrier("car-everglades-coldline")).isPresent();
        assertThat(graph.findIncident("inc-hurricane-pharma-001")).isPresent();
        assertThat(graph.findReplayRun("replay-v3-hurricane-pharma-001")).isPresent();
    }

    @Test
    void missingLookupReturnsEmptySafely() {
        V3DomainGraph graph = loadDocsGraph();

        assertThat(graph.findShipment("shp-does-not-exist")).isEmpty();
        assertThat(graph.getShipmentContext("shp-does-not-exist")).isEmpty();
        assertThat(graph.getIncidentTimeline("inc-does-not-exist")).isEmpty();
        assertThat(graph.getReplayLinkedIncidentContext("replay-does-not-exist")).isEmpty();
    }

    @Test
    void shipmentContextAssemblesLinkedBusinessContext() {
        V3DomainGraph graph = loadDocsGraph();

        V3ShipmentContext context = graph.getShipmentContext("shp-pharma-001").orElseThrow();

        assertThat(context.customer().get("customerId")).isEqualTo("cust-biscayne-pharma");
        assertThat(context.slaPolicy().get("slaPolicyId")).isEqualTo("sla-pharma-critical");
        assertThat(context.commodities()).extracting(row -> row.get("commodityId")).containsExactly("cmd-pharma-vaccine");
        assertThat(context.lane().get("laneId")).isEqualTo("lane-mia-air-doral-pharma");
        assertThat(context.carrier().get("carrierId")).isEqualTo("car-everglades-coldline");
        assertThat(context.originFacility().get("facilityId")).isEqualTo("fac-mia-air-cargo");
        assertThat(context.destinationFacility().get("facilityId")).isEqualTo("fac-doral-warehouse");
        assertThat(context.containerIds()).containsExactly("container-v3-pharma-001");
        assertThat(context.deviceIds()).containsExactly("device-v3-pharma-001");
        assertThat(context.incidents()).extracting(row -> row.get("incidentId")).containsExactly("inc-hurricane-pharma-001");
        assertThat(context.replayRuns()).extracting(row -> row.get("replayRunId")).containsExactly("replay-v3-hurricane-pharma-001");
        assertThat(context.unresolvedReferences()).isEmpty();
        assertThat(context.source().productionData()).isFalse();
    }

    @Test
    void customerImpactSummarizesLinkedShipmentsAndOpenIncidents() {
        V3DomainGraph graph = loadDocsGraph();

        V3CustomerImpact impact = graph.getCustomerImpact("cust-biscayne-pharma").orElseThrow();

        assertThat(impact.shipments()).extracting(row -> row.get("shipmentId")).containsExactly("shp-pharma-001");
        assertThat(impact.openIncidents()).extracting(row -> row.get("incidentId")).containsExactly("inc-hurricane-pharma-001");
        assertThat(impact.affectedLanes()).extracting(row -> row.get("laneId")).containsExactly("lane-mia-air-doral-pharma");
        assertThat(impact.affectedCarriers()).extracting(row -> row.get("carrierId")).containsExactly("car-everglades-coldline");
        assertThat(impact.impactSummary()).containsEntry("shipmentCount", 1);
        assertThat(impact.impactSummary()).containsEntry("openIncidentCount", 1);
        assertThat(impact.impactSummary()).containsEntry("criticalIncidentCount", 1);
    }

    @Test
    void incidentTimelineIncludesLinkedShipmentDecisionAndReplayMetadata() {
        V3DomainGraph graph = loadDocsGraph();

        V3IncidentTimeline timeline = graph.getIncidentTimeline("inc-hurricane-pharma-001").orElseThrow();

        assertThat(timeline.shipment().get("shipmentId")).isEqualTo("shp-pharma-001");
        assertThat(timeline.replayRuns()).extracting(row -> row.get("replayRunId")).containsExactly("replay-v3-hurricane-pharma-001");
        assertThat(timeline.timeline()).extracting(V3TimelineEntry::type)
                .contains("INCIDENT_OPENED", "DECISION_REFERENCE", "REPLAY_RUN_REFERENCE");
        assertThat(timeline.timeline()).extracting(V3TimelineEntry::entityId)
                .contains("decision-v3-pharma-001", "replay-v3-hurricane-pharma-001");
    }

    @Test
    void replayLinkedIncidentContextAssemblesIncidentAndShipmentContext() {
        V3DomainGraph graph = loadDocsGraph();

        V3ReplayLinkedIncidentContext context = graph
                .getReplayLinkedIncidentContext("replay-v3-hurricane-pharma-001")
                .orElseThrow();

        assertThat(context.fixtureOnly()).isTrue();
        assertThat(context.incident().get("incidentId")).isEqualTo("inc-hurricane-pharma-001");
        assertThat(context.shipmentContext().shipmentId()).isEqualTo("shp-pharma-001");
        assertThat(context.unresolvedReferences()).isEmpty();
    }

    @Test
    void invalidFixturesAreRejectedBeforeGraphAssembly() {
        V3DomainFixtureSet invalid = fixtureLoader.load(testFixturePath("missing-reference"));

        assertThatThrownBy(() -> graphLoader.loadValidated(invalid, V3FixtureSourceMetadata.docsFixtures()))
                .isInstanceOf(V3DomainGraphValidationException.class)
                .hasMessageContaining("V3 domain fixtures failed validation");
    }

    private V3DomainGraph loadDocsGraph() {
        return graphLoader.loadValidated(fixtureLoader.load(docsFixturePath()), V3FixtureSourceMetadata.docsFixtures());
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

    private Path testFixturePath(String name) {
        try {
            return Path.of(getClass().getResource("/v3-fixtures/" + name).toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Could not resolve test fixture " + name, e);
        }
    }
}

package com.cco.ontology.fixture;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class V3DigitalTwinGraphLoaderTest {
    @Test
    void validFixturesLoadIntoReadOnlyGraph() {
        V3DigitalTwinGraph graph = new V3DigitalTwinGraphLoader(new V3DigitalTwinFixtureValidator())
                .loadValidated(loadTwinFixtures(), loadDomainFixtures());

        assertThat(graph.getShipmentTwin("shp-pharma-001")).isPresent();
        assertThat(graph.getShipmentTimeline("shp-pharma-001")).isPresent();
        assertThat(graph.getLaneTwin("lane-mia-air-doral-pharma")).isPresent();
        assertThat(graph.getReplaySnapshot("twin-replay-snapshot-pharma-001")).isPresent();
    }

    @Test
    void missingLookupReturnsEmpty() {
        V3DigitalTwinGraph graph = new V3DigitalTwinGraphLoader(new V3DigitalTwinFixtureValidator())
                .loadValidated(loadTwinFixtures(), loadDomainFixtures());

        assertThat(graph.getShipmentTwin("missing-shipment")).isEmpty();
    }

    @Test
    void invalidFixturesAreRejectedBeforeGraphAssembly() {
        V3DigitalTwinFixtureSet fixtures = loadTwinFixtures();
        V3DigitalTwinFixtureSet invalid = new V3DigitalTwinFixtureSet(fixtures.metadataByFile(), List.of(),
                fixtures.containers(), fixtures.facilities(), fixtures.lanes(), fixtures.routeSegments(), fixtures.events(),
                fixtures.predictedStates(), fixtures.advisoryRecommendations(), fixtures.replaySnapshots());

        assertThatThrownBy(() -> new V3DigitalTwinGraphLoader(new V3DigitalTwinFixtureValidator())
                .loadValidated(invalid, loadDomainFixtures()))
                .isInstanceOf(V3DigitalTwinGraphValidationException.class);
    }

    private V3DigitalTwinFixtureSet loadTwinFixtures() {
        return new V3DigitalTwinFixtureLoader().load(docsFixturePath().resolve("digital-twin"));
    }

    private V3DomainFixtureSet loadDomainFixtures() {
        return new V3DomainFixtureLoader().load(docsFixturePath());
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

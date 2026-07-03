package com.cco.ontology.fixture;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class V3DigitalTwinFixtureValidatorTest {
    private final V3DigitalTwinFixtureValidator validator = new V3DigitalTwinFixtureValidator();

    @Test
    void validFixturesPass() {
        V3FixtureValidationResult result = validator.validate(loadTwinFixtures(), loadDomainFixtures());

        assertThat(result.errors()).isEmpty();
    }

    @Test
    void duplicateIdsFail() {
        V3DigitalTwinFixtureSet fixtures = loadTwinFixtures();
        List<Map<String, Object>> shipments = new ArrayList<>(fixtures.shipments());
        shipments.add(new LinkedHashMap<>(shipments.getFirst()));

        V3FixtureValidationResult result = validator.validate(copyWithShipments(fixtures, shipments), loadDomainFixtures());

        assertThat(result.errors())
                .anySatisfy(error -> assertThat(error.message()).contains("Duplicate twin shipment id"));
    }

    @Test
    void missingReferencesFail() {
        V3DigitalTwinFixtureSet fixtures = loadTwinFixtures();
        List<Map<String, Object>> shipments = new ArrayList<>(fixtures.shipments());
        Map<String, Object> brokenShipment = new LinkedHashMap<>(shipments.getFirst());
        brokenShipment.put("customerId", "missing-customer");
        shipments.set(0, brokenShipment);

        V3FixtureValidationResult result = validator.validate(copyWithShipments(fixtures, shipments), loadDomainFixtures());

        assertThat(result.errors())
                .anySatisfy(error -> assertThat(error.message()).contains("Missing customer: missing-customer"));
    }

    @Test
    void invalidMetadataFails() {
        V3DigitalTwinFixtureSet fixtures = loadTwinFixtures();
        Map<String, Map<String, Object>> metadata = new LinkedHashMap<>(fixtures.metadataByFile());
        Map<String, Object> shipmentMetadata = new LinkedHashMap<>(metadata.get("twin-shipments.yml"));
        shipmentMetadata.put("productionData", true);
        metadata.put("twin-shipments.yml", shipmentMetadata);

        V3FixtureValidationResult result = validator.validate(copyWithMetadata(fixtures, metadata), loadDomainFixtures());

        assertThat(result.errors())
                .anySatisfy(error -> assertThat(error.message()).contains("productionData must be false"));
    }

    private V3DigitalTwinFixtureSet copyWithShipments(
            V3DigitalTwinFixtureSet fixtures,
            List<Map<String, Object>> shipments
    ) {
        return new V3DigitalTwinFixtureSet(fixtures.metadataByFile(), shipments, fixtures.containers(), fixtures.facilities(),
                fixtures.lanes(), fixtures.routeSegments(), fixtures.events(), fixtures.predictedStates(),
                fixtures.advisoryRecommendations(), fixtures.replaySnapshots());
    }

    private V3DigitalTwinFixtureSet copyWithMetadata(
            V3DigitalTwinFixtureSet fixtures,
            Map<String, Map<String, Object>> metadata
    ) {
        return new V3DigitalTwinFixtureSet(metadata, fixtures.shipments(), fixtures.containers(), fixtures.facilities(),
                fixtures.lanes(), fixtures.routeSegments(), fixtures.events(), fixtures.predictedStates(),
                fixtures.advisoryRecommendations(), fixtures.replaySnapshots());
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

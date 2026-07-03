package com.cco.ontology.fixture;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class V3DomainFixtureValidatorTest {
    private final V3DomainFixtureLoader loader = new V3DomainFixtureLoader();
    private final V3DomainFixtureValidator validator = new V3DomainFixtureValidator();

    @Test
    void validDocsFixturesPass() {
        V3FixtureValidationResult result = validator.validate(loader.load(docsFixturePath()));

        assertThat(result.errors()).as("validation errors: %s", messages(result.errors())).isEmpty();
    }

    @Test
    void duplicateIdsFail() {
        V3FixtureValidationResult result = validator.validate(loader.load(testFixturePath("duplicate-id")));

        assertThat(messages(result.errors())).anySatisfy(message ->
                assertThat(message).contains("Duplicate customer id: cust-duplicate"));
    }

    @Test
    void missingReferencesFail() {
        V3FixtureValidationResult result = validator.validate(loader.load(testFixturePath("missing-reference")));

        assertThat(messages(result.errors())).anySatisfy(message ->
                assertThat(message).contains("Missing customer: cust-missing referenced by shipment shp-missing-customer"));
        assertThat(messages(result.errors())).anySatisfy(message ->
                assertThat(message).contains("Missing incident: inc-missing referenced by replay run replay-missing-incident"));
    }

    @Test
    void invalidSlaCustomerRelationshipFails() {
        V3FixtureValidationResult result = validator.validate(loader.load(testFixturePath("invalid-sla")));

        assertThat(messages(result.errors())).anySatisfy(message ->
                assertThat(message).contains("SLA sla-wrong-customer referenced by shipment shp-invalid-sla")
                        .contains("belongs to customer cust-two, not cust-one"));
    }

    @Test
    void orphanEntitiesFail() {
        V3FixtureValidationResult result = validator.validate(loader.load(testFixturePath("orphan-entity")));

        assertThat(messages(result.errors())).anySatisfy(message ->
                assertThat(message).contains("Orphan commodity: cmd-unused"));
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

    private List<String> messages(List<V3FixtureValidationError> errors) {
        return errors.stream().map(V3FixtureValidationError::message).toList();
    }
}

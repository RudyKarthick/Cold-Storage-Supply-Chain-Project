package com.cco.ontology.fixture;

public final class V3DigitalTwinGraphLoader {
    private final V3DigitalTwinFixtureValidator validator;

    public V3DigitalTwinGraphLoader(V3DigitalTwinFixtureValidator validator) {
        this.validator = validator;
    }

    public V3DigitalTwinGraph loadValidated(V3DigitalTwinFixtureSet twinFixtures, V3DomainFixtureSet domainFixtures) {
        V3FixtureValidationResult validation = validator.validate(twinFixtures, domainFixtures);
        if (!validation.valid()) {
            throw new V3DigitalTwinGraphValidationException(validation.errors());
        }
        return V3DigitalTwinGraph.from(twinFixtures);
    }
}

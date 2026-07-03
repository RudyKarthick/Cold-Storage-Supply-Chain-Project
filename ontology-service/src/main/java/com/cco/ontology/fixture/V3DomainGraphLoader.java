package com.cco.ontology.fixture;

public final class V3DomainGraphLoader {
    private final V3DomainFixtureValidator validator;

    public V3DomainGraphLoader(V3DomainFixtureValidator validator) {
        this.validator = validator;
    }

    public V3DomainGraph loadValidated(V3DomainFixtureSet fixtures, V3FixtureSourceMetadata source) {
        V3FixtureValidationResult validation = validator.validate(fixtures);
        if (!validation.valid()) {
            throw new V3DomainGraphValidationException(validation.errors());
        }
        return V3DomainGraph.from(fixtures, source);
    }
}

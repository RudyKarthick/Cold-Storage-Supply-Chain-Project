package com.cco.ontology.fixture;

import java.util.List;

public final class V3DomainGraphValidationException extends IllegalArgumentException {
    private final List<V3FixtureValidationError> validationErrors;

    public V3DomainGraphValidationException(List<V3FixtureValidationError> validationErrors) {
        super("V3 domain fixtures failed validation: " + validationErrors);
        this.validationErrors = List.copyOf(validationErrors);
    }

    public List<V3FixtureValidationError> validationErrors() {
        return validationErrors;
    }
}

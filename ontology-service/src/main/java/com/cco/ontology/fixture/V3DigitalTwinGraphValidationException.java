package com.cco.ontology.fixture;

import java.util.List;
import java.util.stream.Collectors;

public final class V3DigitalTwinGraphValidationException extends RuntimeException {
    private final List<V3FixtureValidationError> errors;

    public V3DigitalTwinGraphValidationException(List<V3FixtureValidationError> errors) {
        super(errors.stream().map(V3FixtureValidationError::message).collect(Collectors.joining("; ")));
        this.errors = List.copyOf(errors);
    }

    public List<V3FixtureValidationError> errors() {
        return errors;
    }
}

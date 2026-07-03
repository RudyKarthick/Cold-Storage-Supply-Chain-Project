package com.cco.ontology.fixture;

import java.util.List;

public record V3FixtureValidationResult(List<V3FixtureValidationError> errors) {
    public boolean valid() {
        return errors.isEmpty();
    }
}

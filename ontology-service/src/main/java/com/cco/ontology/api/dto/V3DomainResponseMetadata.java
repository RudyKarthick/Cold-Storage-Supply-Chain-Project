package com.cco.ontology.api.dto;

public record V3DomainResponseMetadata(
        boolean fixtureBacked,
        String source,
        boolean productionData,
        String warning
) {
    public static V3DomainResponseMetadata fixtureBackedReferenceData() {
        return new V3DomainResponseMetadata(
                true,
                "docs/fixtures/v3",
                false,
                "V3 domain context is fixture-backed reference data only."
        );
    }
}

package com.cco.ontology.api.dto;

public record V3DigitalTwinResponseMetadata(
        boolean fixtureBacked,
        String source,
        boolean productionData,
        String warning
) {
    public static V3DigitalTwinResponseMetadata fixtureBackedReferenceData() {
        return new V3DigitalTwinResponseMetadata(
                true,
                "docs/fixtures/v3/digital-twin",
                false,
                "V3 digital twin context is fixture-backed reference data only."
        );
    }
}

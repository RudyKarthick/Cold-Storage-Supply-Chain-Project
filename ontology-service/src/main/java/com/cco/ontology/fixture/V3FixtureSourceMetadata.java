package com.cco.ontology.fixture;

public record V3FixtureSourceMetadata(
        String fixtureSet,
        String fixtureSetVersion,
        boolean productionData
) {
    public static V3FixtureSourceMetadata docsFixtures() {
        return new V3FixtureSourceMetadata("docs/fixtures/v3", "v3-phase-2b-001", false);
    }
}

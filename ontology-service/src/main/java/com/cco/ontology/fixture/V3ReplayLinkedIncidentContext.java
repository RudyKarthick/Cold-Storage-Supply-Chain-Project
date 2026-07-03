package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3ReplayLinkedIncidentContext(
        String replayRunId,
        Map<String, Object> replayRun,
        Map<String, Object> incident,
        V3ShipmentContext shipmentContext,
        boolean fixtureOnly,
        List<V3UnresolvedReference> unresolvedReferences,
        V3FixtureSourceMetadata source
) {
}

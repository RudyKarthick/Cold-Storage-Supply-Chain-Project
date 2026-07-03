package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3IncidentTimeline(
        String incidentId,
        Map<String, Object> incident,
        Map<String, Object> shipment,
        List<V3TimelineEntry> timeline,
        List<Map<String, Object>> replayRuns,
        List<V3UnresolvedReference> unresolvedReferences,
        V3FixtureSourceMetadata source
) {
}

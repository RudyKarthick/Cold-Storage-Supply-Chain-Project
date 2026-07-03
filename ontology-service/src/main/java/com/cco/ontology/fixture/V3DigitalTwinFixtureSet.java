package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3DigitalTwinFixtureSet(
        Map<String, Map<String, Object>> metadataByFile,
        List<Map<String, Object>> shipments,
        List<Map<String, Object>> containers,
        List<Map<String, Object>> facilities,
        List<Map<String, Object>> lanes,
        List<Map<String, Object>> routeSegments,
        List<Map<String, Object>> events,
        List<Map<String, Object>> predictedStates,
        List<Map<String, Object>> advisoryRecommendations,
        List<Map<String, Object>> replaySnapshots
) {
}

package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3DomainFixtureSet(
        List<Map<String, Object>> customers,
        List<Map<String, Object>> slaPolicies,
        List<Map<String, Object>> commodities,
        List<Map<String, Object>> facilities,
        List<Map<String, Object>> warehouses,
        List<Map<String, Object>> carriers,
        List<Map<String, Object>> transportLanes,
        List<Map<String, Object>> operators,
        List<Map<String, Object>> shipments,
        List<Map<String, Object>> incidents,
        List<Map<String, Object>> replayRuns
) {
    public static V3DomainFixtureSet empty() {
        return new V3DomainFixtureSet(
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }
}

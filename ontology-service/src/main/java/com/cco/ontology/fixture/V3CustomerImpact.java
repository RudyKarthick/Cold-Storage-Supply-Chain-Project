package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3CustomerImpact(
        String customerId,
        Map<String, Object> customer,
        Map<String, Object> defaultSlaPolicy,
        List<Map<String, Object>> shipments,
        List<Map<String, Object>> openIncidents,
        List<Map<String, Object>> affectedLanes,
        List<Map<String, Object>> affectedFacilities,
        List<Map<String, Object>> affectedCarriers,
        Map<String, Integer> impactSummary,
        List<V3UnresolvedReference> unresolvedReferences,
        V3FixtureSourceMetadata source
) {
}

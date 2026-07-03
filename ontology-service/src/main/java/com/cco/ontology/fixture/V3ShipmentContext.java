package com.cco.ontology.fixture;

import java.util.List;
import java.util.Map;

public record V3ShipmentContext(
        String shipmentId,
        Map<String, Object> shipment,
        Map<String, Object> customer,
        Map<String, Object> slaPolicy,
        List<Map<String, Object>> commodities,
        Map<String, Object> lane,
        Map<String, Object> carrier,
        Map<String, Object> originFacility,
        Map<String, Object> destinationFacility,
        List<String> containerIds,
        List<String> deviceIds,
        List<Map<String, Object>> incidents,
        List<Map<String, Object>> replayRuns,
        List<V3UnresolvedReference> unresolvedReferences,
        V3FixtureSourceMetadata source
) {
}

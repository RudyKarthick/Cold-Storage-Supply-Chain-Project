package com.cco.bff.clients;

import com.fasterxml.jackson.databind.JsonNode;

public interface OntologyClient {
    JsonNode graph(String containerId);

    default JsonNode customerPriority(String customerId) {
        throw new UnsupportedOperationException("customer priority lookup is not implemented");
    }

    default JsonNode customerSlaPolicy(String customerId) {
        throw new UnsupportedOperationException("customer SLA lookup is not implemented");
    }

    default JsonNode slaPolicy(String policyId) {
        throw new UnsupportedOperationException("SLA policy lookup is not implemented");
    }

    default JsonNode lane(String laneId) {
        throw new UnsupportedOperationException("lane lookup is not implemented");
    }

    default JsonNode facility(String facilityId) {
        throw new UnsupportedOperationException("facility lookup is not implemented");
    }

    default JsonNode warehouse(String warehouseId) {
        throw new UnsupportedOperationException("warehouse lookup is not implemented");
    }

    default JsonNode v3ShipmentContext(String shipmentId) {
        throw new UnsupportedOperationException("V3 shipment context lookup is not implemented");
    }

    default JsonNode v3CustomerImpact(String customerId) {
        throw new UnsupportedOperationException("V3 customer impact lookup is not implemented");
    }

    default JsonNode v3IncidentTimeline(String incidentId) {
        throw new UnsupportedOperationException("V3 incident timeline lookup is not implemented");
    }

    default JsonNode v3ReplayLinkedIncidentContext(String replayRunId) {
        throw new UnsupportedOperationException("V3 replay-linked incident context lookup is not implemented");
    }

    default JsonNode v3DigitalTwinShipment(String shipmentId) {
        throw new UnsupportedOperationException("V3 digital twin shipment lookup is not implemented");
    }

    default JsonNode v3DigitalTwinShipmentTimeline(String shipmentId) {
        throw new UnsupportedOperationException("V3 digital twin shipment timeline lookup is not implemented");
    }

    default JsonNode v3DigitalTwinLane(String laneId) {
        throw new UnsupportedOperationException("V3 digital twin lane lookup is not implemented");
    }

    default JsonNode v3DigitalTwinReplaySnapshot(String replaySnapshotId) {
        throw new UnsupportedOperationException("V3 digital twin replay snapshot lookup is not implemented");
    }
}

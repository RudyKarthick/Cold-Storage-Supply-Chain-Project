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
}

package com.cco.ontology.domain.model;

public record Customer(
        String customerId,
        String name,
        CustomerPriority priority,
        String slaPolicyId
) {
}

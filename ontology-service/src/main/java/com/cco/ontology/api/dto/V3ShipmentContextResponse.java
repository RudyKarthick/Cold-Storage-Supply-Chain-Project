package com.cco.ontology.api.dto;

import com.cco.ontology.fixture.V3ShipmentContext;

public record V3ShipmentContextResponse(
        V3DomainResponseMetadata metadata,
        V3ShipmentContext data
) {
}

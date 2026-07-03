package com.cco.ontology.api.dto;

import com.cco.ontology.fixture.V3CustomerImpact;

public record V3CustomerImpactResponse(
        V3DomainResponseMetadata metadata,
        V3CustomerImpact data
) {
}

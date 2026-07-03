package com.cco.ontology.api.dto;

import com.cco.ontology.fixture.V3ReplayLinkedIncidentContext;

public record V3ReplayLinkedIncidentContextResponse(
        V3DomainResponseMetadata metadata,
        V3ReplayLinkedIncidentContext data
) {
}

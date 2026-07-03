package com.cco.ontology.api.dto;

import com.cco.ontology.fixture.V3IncidentTimeline;

public record V3IncidentTimelineResponse(
        V3DomainResponseMetadata metadata,
        V3IncidentTimeline data
) {
}

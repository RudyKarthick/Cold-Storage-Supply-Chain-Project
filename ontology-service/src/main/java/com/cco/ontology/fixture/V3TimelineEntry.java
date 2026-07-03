package com.cco.ontology.fixture;

public record V3TimelineEntry(
        int sequence,
        String type,
        String entityId,
        String timestamp,
        String summary
) {
}

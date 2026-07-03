package com.cco.ontology.api.dto;

public record V3DigitalTwinErrorResponse(
        String error,
        String message,
        V3DigitalTwinResponseMetadata metadata
) {
}

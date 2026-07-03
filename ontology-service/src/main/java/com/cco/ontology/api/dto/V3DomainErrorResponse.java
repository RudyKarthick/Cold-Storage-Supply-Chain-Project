package com.cco.ontology.api.dto;

public record V3DomainErrorResponse(
        String error,
        String message,
        V3DomainResponseMetadata metadata
) {
}

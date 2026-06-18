package com.cco.knowledge.domain.model;

import java.util.Objects;

public record Document(
        String documentId,
        String sourceId,
        DocumentType type,
        String contentHash,
        String text
) {
    public Document {
        Objects.requireNonNull(documentId, "documentId is required");
        Objects.requireNonNull(sourceId, "sourceId is required");
        Objects.requireNonNull(type, "type is required");
        Objects.requireNonNull(contentHash, "contentHash is required");
        Objects.requireNonNull(text, "text is required");
    }
}

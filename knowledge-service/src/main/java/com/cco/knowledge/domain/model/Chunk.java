package com.cco.knowledge.domain.model;

import java.util.Objects;

public record Chunk(
        String chunkId,
        String documentId,
        String sourceId,
        int ordinal,
        String text,
        String citation
) {
    public Chunk {
        Objects.requireNonNull(chunkId, "chunkId is required");
        Objects.requireNonNull(documentId, "documentId is required");
        Objects.requireNonNull(sourceId, "sourceId is required");
        Objects.requireNonNull(text, "text is required");
        Objects.requireNonNull(citation, "citation is required");
    }
}

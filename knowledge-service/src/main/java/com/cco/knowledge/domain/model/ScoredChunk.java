package com.cco.knowledge.domain.model;

public record ScoredChunk(
        Chunk chunk,
        double score
) {
}

package com.cco.knowledge.api.dto;

import com.cco.knowledge.domain.model.ScoredChunk;

public record RetrievedChunk(
        String chunkId,
        String sourceId,
        String text,
        double score,
        String citation
) {
    public static RetrievedChunk from(ScoredChunk scoredChunk) {
        return new RetrievedChunk(
                scoredChunk.chunk().chunkId(),
                scoredChunk.chunk().sourceId(),
                scoredChunk.chunk().text(),
                scoredChunk.score(),
                scoredChunk.chunk().citation()
        );
    }
}

package com.cco.knowledge.domain.service;

import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.ScoredChunk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HybridRankerTest {

    private final HybridRanker ranker = new HybridRanker();

    @Test
    void mergesVectorAndKeywordHitsByChunkIdAndOrdersByCombinedScore() {
        Chunk salmon = chunk("chunk-salmon", "salmon handling expedite");
        Chunk dscsa = chunk("chunk-dscsa", "dscsa records");
        Chunk runbook = chunk("chunk-runbook", "runbook outage");

        var ranked = ranker.merge(
                List.of(new ScoredChunk(salmon, 0.80), new ScoredChunk(runbook, 0.70)),
                List.of(new ScoredChunk(salmon, 0.90), new ScoredChunk(dscsa, 1.40)),
                3
        );

        assertThat(ranked).extracting(scored -> scored.chunk().chunkId())
                .containsExactly("chunk-salmon", "chunk-dscsa", "chunk-runbook");
        assertThat(ranked.getFirst().score()).isGreaterThan(ranked.get(1).score());
    }

    private Chunk chunk(String id, String text) {
        return new Chunk(id, "doc-1", "source-1", 0, text, "source-1#chunk-0");
    }
}

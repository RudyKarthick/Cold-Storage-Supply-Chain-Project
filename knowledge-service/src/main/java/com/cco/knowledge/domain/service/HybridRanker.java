package com.cco.knowledge.domain.service;

import com.cco.knowledge.domain.model.ScoredChunk;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class HybridRanker {

    private static final double VECTOR_WEIGHT = 0.65;
    private static final double KEYWORD_WEIGHT = 0.35;

    public List<ScoredChunk> merge(List<ScoredChunk> vectorHits, List<ScoredChunk> keywordHits, int topK) {
        Map<String, Candidate> candidates = new LinkedHashMap<>();
        for (ScoredChunk hit : vectorHits) {
            candidates.computeIfAbsent(hit.chunk().chunkId(), ignored -> new Candidate(hit))
                    .vectorScore = Math.max(candidates.get(hit.chunk().chunkId()).vectorScore, hit.score());
        }
        for (ScoredChunk hit : keywordHits) {
            candidates.computeIfAbsent(hit.chunk().chunkId(), ignored -> new Candidate(hit))
                    .keywordScore = Math.max(candidates.get(hit.chunk().chunkId()).keywordScore, hit.score());
        }
        return candidates.values().stream()
                .map(candidate -> new ScoredChunk(
                        candidate.hit.chunk(),
                        (candidate.vectorScore * VECTOR_WEIGHT) + (candidate.keywordScore * KEYWORD_WEIGHT)
                ))
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed()
                        .thenComparing(scored -> scored.chunk().chunkId()))
                .limit(topK)
                .toList();
    }

    private static final class Candidate {
        private final ScoredChunk hit;
        private double vectorScore;
        private double keywordScore;

        private Candidate(ScoredChunk hit) {
            this.hit = hit;
        }
    }
}

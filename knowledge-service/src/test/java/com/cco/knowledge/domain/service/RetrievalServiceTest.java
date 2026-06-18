package com.cco.knowledge.domain.service;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.ScoredChunk;
import com.cco.knowledge.domain.port.EmbeddingPort;
import com.cco.knowledge.domain.port.KeywordSearchPort;
import com.cco.knowledge.domain.port.VectorStorePort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RetrievalServiceTest {

    @Test
    void retrievesHybridRankedChunksWithFakeEmbedding() {
        KnowledgeProperties properties = new KnowledgeProperties();
        properties.setTopK(2);
        EmbeddingPort embedding = text -> new double[]{1.0, 0.0};
        Chunk salmon = chunk("chunk-salmon", "salmon must remain cold");
        Chunk dscsa = chunk("chunk-dscsa", "dscsa record keeping");
        VectorStorePort vectorStore = new InMemoryVectorStore(List.of(
                new ScoredChunk(salmon, 0.9),
                new ScoredChunk(dscsa, 0.2)
        ));
        KeywordSearchPort keyword = (query, topK) -> List.of(new ScoredChunk(dscsa, 1.0));
        RetrievalService service = new RetrievalService(embedding, vectorStore, keyword, new HybridRanker(), properties);

        var results = service.retrieve("salmon records", null);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(scored -> scored.chunk().chunkId())
                .containsExactly("chunk-salmon", "chunk-dscsa");
    }

    @Test
    void fallsBackToKeywordSearchWhenEmbeddingsAreUnavailable() {
        KnowledgeProperties properties = new KnowledgeProperties();
        properties.setTopK(2);
        EmbeddingPort embedding = text -> {
            throw new IllegalStateException("embedding service unavailable");
        };
        Chunk salmon = chunk("chunk-salmon", "salmon handling");
        Chunk backup = chunk("chunk-backup", "backup cold-chain runbook");
        VectorStorePort vectorStore = new InMemoryVectorStore(List.of());
        KeywordSearchPort keyword = (query, topK) -> List.of(
                new ScoredChunk(salmon, 1.0),
                new ScoredChunk(backup, 0.8),
                new ScoredChunk(chunk("chunk-extra", "extra"), 0.1)
        );
        RetrievalService service = new RetrievalService(embedding, vectorStore, keyword, new HybridRanker(), properties);

        var results = service.retrieve("salmon expedite", null);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(scored -> scored.chunk().chunkId())
                .containsExactly("chunk-salmon", "chunk-backup");
    }

    private Chunk chunk(String id, String text) {
        return new Chunk(id, "doc-1", "source-1", 0, text, "source-1#chunk-0");
    }

    private record InMemoryVectorStore(List<ScoredChunk> hits) implements VectorStorePort {
        @Override
        public void replaceDocumentChunks(com.cco.knowledge.domain.model.Document document,
                                          List<Chunk> chunks,
                                          List<double[]> embeddings) {
        }

        @Override
        public List<ScoredChunk> search(double[] embedding, int topK) {
            return hits.stream().limit(topK).toList();
        }

        @Override
        public long countChunksForSource(String sourceId) {
            return hits.size();
        }
    }
}

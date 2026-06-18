package com.cco.knowledge.domain.service;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.model.ScoredChunk;
import com.cco.knowledge.domain.port.EmbeddingPort;
import com.cco.knowledge.domain.port.KeywordSearchPort;
import com.cco.knowledge.domain.port.VectorStorePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RetrievalService {

    private static final Logger log = LoggerFactory.getLogger(RetrievalService.class);

    private final EmbeddingPort embeddingPort;
    private final VectorStorePort vectorStorePort;
    private final KeywordSearchPort keywordSearchPort;
    private final HybridRanker ranker;
    private final KnowledgeProperties properties;

    public RetrievalService(EmbeddingPort embeddingPort,
                            VectorStorePort vectorStorePort,
                            KeywordSearchPort keywordSearchPort,
                            HybridRanker ranker,
                            KnowledgeProperties properties) {
        this.embeddingPort = embeddingPort;
        this.vectorStorePort = vectorStorePort;
        this.keywordSearchPort = keywordSearchPort;
        this.ranker = ranker;
        this.properties = properties;
    }

    public List<ScoredChunk> retrieve(String query, Integer requestedTopK) {
        int topK = requestedTopK == null || requestedTopK <= 0 ? properties.getTopK() : requestedTopK;
        List<ScoredChunk> keywordHits = keywordSearchPort.search(query, topK * 2);
        List<ScoredChunk> vectorHits;
        try {
            double[] queryEmbedding = embeddingPort.embed(query);
            vectorHits = vectorStorePort.search(queryEmbedding, topK * 2);
        } catch (RuntimeException ex) {
            log.warn("Embedding retrieval unavailable; falling back to keyword retrieval", ex);
            return keywordHits.stream().limit(topK).toList();
        }
        return ranker.merge(vectorHits, keywordHits, topK);
    }
}

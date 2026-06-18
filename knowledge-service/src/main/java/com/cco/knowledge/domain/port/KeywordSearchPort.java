package com.cco.knowledge.domain.port;

import com.cco.knowledge.domain.model.ScoredChunk;

import java.util.List;

public interface KeywordSearchPort {
    List<ScoredChunk> search(String query, int topK);
}

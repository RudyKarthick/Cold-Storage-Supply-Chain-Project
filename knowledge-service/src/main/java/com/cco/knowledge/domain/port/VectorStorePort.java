package com.cco.knowledge.domain.port;

import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.Document;
import com.cco.knowledge.domain.model.ScoredChunk;

import java.util.List;

public interface VectorStorePort {
    void replaceDocumentChunks(Document document, List<Chunk> chunks, List<double[]> embeddings);

    List<ScoredChunk> search(double[] embedding, int topK);

    long countChunksForSource(String sourceId);
}

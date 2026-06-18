package com.cco.knowledge.domain.service;

import com.cco.knowledge.domain.model.Document;
import com.cco.knowledge.domain.model.DocumentType;
import com.cco.knowledge.domain.port.EmbeddingPort;
import com.cco.knowledge.domain.port.VectorStorePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class IngestionService {

    private final Chunker chunker;
    private final EmbeddingPort embeddingPort;
    private final VectorStorePort vectorStorePort;

    public IngestionService(Chunker chunker,
                            EmbeddingPort embeddingPort,
                            VectorStorePort vectorStorePort) {
        this.chunker = chunker;
        this.embeddingPort = embeddingPort;
        this.vectorStorePort = vectorStorePort;
    }

    @Transactional
    public IngestResult ingest(String sourceId, DocumentType type, String text) {
        String hash = sha256(text);
        Document document = new Document("doc-" + sha256(sourceId + ":" + hash).substring(0, 24),
                sourceId, type, hash, text);
        var chunks = chunker.chunk(document);
        var embeddings = chunks.stream()
                .map(chunk -> embeddingPort.embed(chunk.text()))
                .toList();
        vectorStorePort.replaceDocumentChunks(document, chunks, embeddings);
        return new IngestResult(document.documentId(), document.contentHash(), chunks.size());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public record IngestResult(String documentId, String contentHash, int chunkCount) {
    }
}

package com.cco.knowledge.domain.service;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Component
public class Chunker {

    private final int maxTokens;
    private final int overlapTokens;

    @Autowired
    public Chunker(KnowledgeProperties properties) {
        this(properties.getMaxChunkTokens(), properties.getOverlapTokens());
    }

    public Chunker(int maxTokens, int overlapTokens) {
        if (maxTokens <= 0) {
            throw new IllegalArgumentException("maxTokens must be positive");
        }
        if (overlapTokens < 0 || overlapTokens >= maxTokens) {
            throw new IllegalArgumentException("overlapTokens must be >= 0 and < maxTokens");
        }
        this.maxTokens = maxTokens;
        this.overlapTokens = overlapTokens;
    }

    public List<Chunk> chunk(Document document) {
        String[] tokens = document.text().trim().isEmpty() ? new String[0] : document.text().trim().split("\\s+");
        if (tokens.length == 0) {
            return List.of();
        }
        List<Chunk> chunks = new ArrayList<>();
        int start = 0;
        int ordinal = 0;
        while (start < tokens.length) {
            int end = Math.min(tokens.length, start + maxTokens);
            String text = String.join(" ", List.of(tokens).subList(start, end));
            String chunkId = stableId(document.documentId(), ordinal, text);
            chunks.add(new Chunk(
                    chunkId,
                    document.documentId(),
                    document.sourceId(),
                    ordinal,
                    text,
                    document.sourceId() + "#chunk-" + ordinal
            ));
            if (end == tokens.length) {
                break;
            }
            start = end - overlapTokens;
            ordinal++;
        }
        return chunks;
    }

    private String stableId(String documentId, int ordinal, String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((documentId + ":" + ordinal + ":" + text).getBytes(StandardCharsets.UTF_8));
            return "chunk-" + HexFormat.of().formatHex(hash).substring(0, 24);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}

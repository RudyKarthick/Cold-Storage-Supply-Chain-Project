package com.cco.knowledge.persistence.postgres;

import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.Document;
import com.cco.knowledge.domain.model.ScoredChunk;
import com.cco.knowledge.domain.port.VectorStorePort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Component
public class PgVectorStore implements VectorStorePort {

    private final JdbcTemplate jdbcTemplate;
    private final ChunkRepository chunkRepository;

    public PgVectorStore(JdbcTemplate jdbcTemplate, ChunkRepository chunkRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.chunkRepository = chunkRepository;
    }

    @Override
    @Transactional
    public void replaceDocumentChunks(Document document, List<Chunk> chunks, List<double[]> embeddings) {
        if (chunks.size() != embeddings.size()) {
            throw new IllegalArgumentException("chunks and embeddings must have the same size");
        }
        Instant now = Instant.now();
        jdbcTemplate.update("""
                        INSERT INTO documents (document_id, source_id, document_type, content_hash, text, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (document_id) DO UPDATE SET
                            source_id = EXCLUDED.source_id,
                            document_type = EXCLUDED.document_type,
                            content_hash = EXCLUDED.content_hash,
                            text = EXCLUDED.text,
                            updated_at = EXCLUDED.updated_at
                        """,
                document.documentId(), document.sourceId(), document.type().name(), document.contentHash(), document.text(),
                Timestamp.from(now), Timestamp.from(now));
        jdbcTemplate.update("DELETE FROM chunks WHERE document_id = ?", document.documentId());
        for (int i = 0; i < chunks.size(); i++) {
            Chunk chunk = chunks.get(i);
            double[] embedding = embeddings.get(i);
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                        INSERT INTO chunks (chunk_id, document_id, source_id, chunk_ordinal, text, citation, embedding)
                        VALUES (?, ?, ?, ?, ?, ?, ?::vector)
                        """);
                ps.setString(1, chunk.chunkId());
                ps.setString(2, chunk.documentId());
                ps.setString(3, chunk.sourceId());
                ps.setInt(4, chunk.ordinal());
                ps.setString(5, chunk.text());
                ps.setString(6, chunk.citation());
                ps.setString(7, vectorLiteral(embedding));
                return ps;
            });
        }
    }

    @Override
    public List<ScoredChunk> search(double[] embedding, int topK) {
        return jdbcTemplate.query(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    SELECT chunk_id, document_id, source_id, chunk_ordinal, text, citation,
                           1 - (embedding <=> ?::vector) AS score
                    FROM chunks
                    ORDER BY embedding <=> ?::vector
                    LIMIT ?
                    """);
            String vector = vectorLiteral(embedding);
            ps.setString(1, vector);
            ps.setString(2, vector);
            ps.setInt(3, topK);
            return ps;
        }, (rs, rowNum) -> new ScoredChunk(
                new Chunk(
                        rs.getString("chunk_id"),
                        rs.getString("document_id"),
                        rs.getString("source_id"),
                        rs.getInt("chunk_ordinal"),
                        rs.getString("text"),
                        rs.getString("citation")
                ),
                rs.getDouble("score")
        ));
    }

    @Override
    public long countChunksForSource(String sourceId) {
        return chunkRepository.countBySourceId(sourceId);
    }

    private String vectorLiteral(double[] embedding) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(embedding[i]);
        }
        return builder.append(']').toString();
    }
}

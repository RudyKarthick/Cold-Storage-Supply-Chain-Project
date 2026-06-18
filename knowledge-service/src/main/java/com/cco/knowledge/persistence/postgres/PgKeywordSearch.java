package com.cco.knowledge.persistence.postgres;

import com.cco.knowledge.domain.model.Chunk;
import com.cco.knowledge.domain.model.ScoredChunk;
import com.cco.knowledge.domain.port.KeywordSearchPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PgKeywordSearch implements KeywordSearchPort {

    private final JdbcTemplate jdbcTemplate;

    public PgKeywordSearch(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<ScoredChunk> search(String query, int topK) {
        return jdbcTemplate.query("""
                        SELECT chunk_id, document_id, source_id, chunk_ordinal, text, citation,
                               ts_rank_cd(search_vector, plainto_tsquery('english', ?)) AS score
                        FROM chunks
                        WHERE search_vector @@ plainto_tsquery('english', ?)
                        ORDER BY score DESC
                        LIMIT ?
                        """,
                (rs, rowNum) -> new ScoredChunk(
                        new Chunk(
                                rs.getString("chunk_id"),
                                rs.getString("document_id"),
                                rs.getString("source_id"),
                                rs.getInt("chunk_ordinal"),
                                rs.getString("text"),
                                rs.getString("citation")
                        ),
                        rs.getDouble("score")
                ),
                query, query, topK);
    }
}

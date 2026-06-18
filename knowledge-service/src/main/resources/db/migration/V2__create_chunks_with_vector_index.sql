CREATE TABLE chunks (
    chunk_id TEXT PRIMARY KEY,
    document_id TEXT NOT NULL REFERENCES documents(document_id) ON DELETE CASCADE,
    source_id TEXT NOT NULL,
    chunk_ordinal INTEGER NOT NULL,
    text TEXT NOT NULL,
    citation TEXT NOT NULL,
    embedding vector(768) NOT NULL,
    search_vector tsvector GENERATED ALWAYS AS (to_tsvector('english', text)) STORED
);

CREATE INDEX idx_chunks_document
    ON chunks (document_id);

CREATE INDEX idx_chunks_search_vector
    ON chunks USING gin (search_vector);

CREATE INDEX idx_chunks_embedding_ivfflat
    ON chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 16);

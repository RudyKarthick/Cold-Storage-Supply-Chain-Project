package com.cco.knowledge.persistence.postgres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chunks")
public class ChunkEntity {

    @Id
    @Column(name = "chunk_id")
    private String chunkId;

    @Column(name = "document_id", nullable = false)
    private String documentId;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Column(name = "chunk_ordinal", nullable = false)
    private int chunkOrdinal;

    @Column(nullable = false)
    private String text;

    @Column(nullable = false)
    private String citation;

    protected ChunkEntity() {
    }

    public ChunkEntity(String chunkId,
                       String documentId,
                       String sourceId,
                       int chunkOrdinal,
                       String text,
                       String citation) {
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.sourceId = sourceId;
        this.chunkOrdinal = chunkOrdinal;
        this.text = text;
        this.citation = citation;
    }

    public String getChunkId() {
        return chunkId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getSourceId() {
        return sourceId;
    }

    public int getChunkOrdinal() {
        return chunkOrdinal;
    }

    public String getText() {
        return text;
    }

    public String getCitation() {
        return citation;
    }
}

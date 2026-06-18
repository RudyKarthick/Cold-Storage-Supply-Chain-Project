package com.cco.knowledge.persistence.postgres;

import com.cco.knowledge.domain.model.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "documents")
public class DocumentEntity {

    @Id
    @Column(name = "document_id")
    private String documentId;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false)
    private DocumentType documentType;

    @Column(name = "content_hash", nullable = false)
    private String contentHash;

    @Column(nullable = false)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentEntity() {
    }

    public DocumentEntity(String documentId,
                          String sourceId,
                          DocumentType documentType,
                          String contentHash,
                          String text,
                          Instant createdAt,
                          Instant updatedAt) {
        this.documentId = documentId;
        this.sourceId = sourceId;
        this.documentType = documentType;
        this.contentHash = contentHash;
        this.text = text;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getSourceId() {
        return sourceId;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public String getContentHash() {
        return contentHash;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

package com.cco.ontology.persistence.postgres;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * JPA entity for a temporal edge in the supply-chain graph.
 * valid_to is nullable — NULL means the relation is currently active.
 *
 * <p>TODO FR-ONT-01: index (from_id, relation_type, valid_from, valid_to) required for as-of queries
 * <p>TODO EC-BIZ-03: use RelationRepository.closeActiveRelation() to set valid_to on reassignment
 */
@Entity
@Table(name = "temporal_relations",
        indexes = {
                @Index(name = "idx_relation_from_type_time",
                        columnList = "fromId, relationType, validFrom, validTo")
        })
public class RelationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fromId;

    @Column(nullable = false)
    private String toId;

    @Column(nullable = false)
    private String relationType;

    @Column(nullable = false)
    private Instant validFrom;

    private Instant validTo;    // null = currently active

    protected RelationEntity() {}

    public RelationEntity(String fromId, String toId, String relationType,
                          Instant validFrom, Instant validTo) {
        this.fromId = fromId;
        this.toId = toId;
        this.relationType = relationType;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    public Long getId() { return id; }
    public String getFromId() { return fromId; }
    public String getToId() { return toId; }
    public String getRelationType() { return relationType; }
    public Instant getValidFrom() { return validFrom; }
    public Instant getValidTo() { return validTo; }
    public void setValidTo(Instant validTo) { this.validTo = validTo; }
}

package com.cco.ontology.domain.port;

import com.cco.ontology.domain.model.TemporalRelation;

import java.time.Instant;
import java.util.List;

/**
 * Persistence port for temporal edges.
 *
 * <p>TODO FR-ONT-01: findByFromIdAndType + asOf filtering is the hot path for graph resolution.
 * Index on (from_id, relation_type, valid_from, valid_to) is critical.
 */
public interface RelationStorePort {

    void save(TemporalRelation relation);

    /**
     * Returns all relations of a given type starting from {@code fromId}
     * that were active at {@code asOf} (i.e., validFrom ≤ asOf < validTo or validTo is null).
     */
    List<TemporalRelation> findActiveAt(String fromId, TemporalRelation.RelationType type, Instant asOf);

    /**
     * Closes an open relation by setting its validTo timestamp. EC-BIZ-03.
     */
    void closeRelation(String fromId, String toId, TemporalRelation.RelationType type, Instant closedAt);
}

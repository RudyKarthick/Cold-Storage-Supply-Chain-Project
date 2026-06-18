package com.cco.ontology.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * TODO FR-ONT-01: findActiveAt is the critical as-of query path.
 * TODO EC-BIZ-03: closeActiveRelation sets valid_to on the open edge before opening a new one.
 */
@Repository
public interface RelationRepository extends JpaRepository<RelationEntity, Long> {

    @Query("""
            SELECT r FROM RelationEntity r
            WHERE r.fromId = :fromId
              AND r.relationType = :relationType
              AND r.validFrom <= :asOf
              AND (r.validTo IS NULL OR r.validTo > :asOf)
            """)
    List<RelationEntity> findActiveAt(String fromId, String relationType, Instant asOf);

    @Modifying
    @Query("""
            UPDATE RelationEntity r
            SET r.validTo = :closedAt
            WHERE r.fromId = :fromId
              AND r.toId = :toId
              AND r.relationType = :relationType
              AND r.validTo IS NULL
            """)
    int closeActiveRelation(String fromId, String toId, String relationType, Instant closedAt);
}

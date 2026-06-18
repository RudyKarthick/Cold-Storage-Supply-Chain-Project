package com.cco.ontology.domain.model;

import java.time.Instant;

/**
 * A directed, time-bounded edge in the supply-chain entity graph.
 * Every relationship (container→batch, container→sensor, container→carrier)
 * is represented as a TemporalRelation so any past state is reconstructable.
 *
 * <p>validTo == null means the relation is currently active ("open interval").
 *
 * <p>TODO FR-ONT-01: TemporalGraphResolver uses validFrom/validTo to answer as-of queries
 * <p>TODO EC-BIZ-03: mid-shipment reassignment = close old relation (set validTo) + open new one
 */
public record TemporalRelation(
        String fromId,
        String toId,
        RelationType type,
        Instant validFrom,
        Instant validTo          // null = currently active
) {

    public boolean activeAt(Instant point) {
        return !point.isBefore(validFrom)
                && (validTo == null || point.isBefore(validTo));
    }

    public enum RelationType {
        CONTAINER_BATCH,
        CONTAINER_SENSOR,
        CONTAINER_CARRIER
    }
}

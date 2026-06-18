package com.cco.ontology.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * The complete entity graph snapshot for a container at a specific point in time.
 * Built by TemporalGraphResolver from a set of TemporalRelation edges.
 *
 * <p>This is a pure domain value: no JPA, no Spring — safe to construct in unit tests
 * with in-memory data.
 *
 * <p>TODO FR-ONT-01: TemporalGraphResolver.resolve() returns this
 * <p>TODO FR-ONT-02: when container is reused, batch/carrier/sensors reflect the correct shipment
 */
public record ResolvedGraph(
        ReeferContainer container,
        Instant asOf,
        List<Sensor> sensors,
        PerishableBatch batch,
        Carrier carrier,
        ThermalProfile effectiveProfile    // tightest profile for the batch
) {}

package com.cco.ontology.domain.model;

/**
 * A refrigerated container ("reefer") identity.
 * The container itself is stable; what changes over time are its relations
 * to batches, sensors, and carriers — modelled as TemporalRelation edges.
 *
 * <p>TODO FR-ONT-02: support reefer reuse — container identity is reused across shipments,
 * disambiguated by TemporalRelation.validFrom / validTo on the container→batch edge.
 */
public record ReeferContainer(String containerId, String isoCode) {}

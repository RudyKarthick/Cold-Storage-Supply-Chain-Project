package com.cco.ontology.domain.model;

/**
 * A logistics carrier responsible for a shipment leg.
 *
 * <p>TODO EC-BIZ-03: carrier assignment can change mid-shipment; the carrier→container
 * relation is temporal (validFrom/validTo) so as-of queries resolve the correct carrier.
 */
public record Carrier(String carrierId, String name, String scacCode) {}

package com.cco.ontology.domain.model;

/**
 * A shipment of perishable goods with a known commodity class.
 * The batch determines which ThermalProfile applies.
 *
 * <p>TODO FR-ONT-03: batchId links to a ThermalProfile via CommodityClass
 * <p>TODO FR-ONT-04: when multiple batches share a container, ThermalProfileService picks tightest
 */
public record PerishableBatch(
        String batchId,
        CommodityClass commodityClass,
        String lotId,
        String customsDeclarationId
) {}

package com.cco.ontology.api.dto;

/**
 * API projection of a ThermalProfile domain object.
 * Used both standalone (per batch) and embedded inside ContainerGraphView.
 *
 * <p>TODO FR-ONT-03: map from ThermalProfile domain object
 * <p>TODO NFR-MAINT-01: values come from config/DB seed, never hardcoded
 */
public record ThermalProfileView(
        String commodityClass,
        double idealTempCelsius,
        double minTempCelsius,
        double maxTempCelsius,
        double baselineShelfLifeHours
) {}

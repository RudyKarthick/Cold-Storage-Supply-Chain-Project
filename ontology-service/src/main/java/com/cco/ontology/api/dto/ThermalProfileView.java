package com.cco.ontology.api.dto;

/**
 * API projection of a ThermalProfile domain object.
 * Used both standalone (per batch) and embedded inside ContainerGraphView.
 */
public record ThermalProfileView(
        String commodityClass,
        double idealTempCelsius,
        double minTempCelsius,
        double maxTempCelsius,
        double baselineShelfLifeHours
) {}

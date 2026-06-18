package com.cco.feature.domain.model;

public record ThermalTolerance(
        double minTempCelsius,
        double maxTempCelsius,
        double idealTempCelsius
) {
}

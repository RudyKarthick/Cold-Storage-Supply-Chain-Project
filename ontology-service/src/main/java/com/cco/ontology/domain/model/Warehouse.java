package com.cco.ontology.domain.model;

public record Warehouse(
        String warehouseId,
        String name,
        String facilityId,
        String temperatureZone
) {
}

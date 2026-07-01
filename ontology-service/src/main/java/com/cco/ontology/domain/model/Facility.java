package com.cco.ontology.domain.model;

public record Facility(
        String facilityId,
        String name,
        String facilityType,
        String city,
        String country,
        String timezone
) {
}

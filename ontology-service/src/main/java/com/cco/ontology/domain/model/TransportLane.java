package com.cco.ontology.domain.model;

public record TransportLane(
        String laneId,
        String originFacilityId,
        String destinationFacilityId,
        String carrierId,
        String mode,
        double plannedDurationHours
) {
}

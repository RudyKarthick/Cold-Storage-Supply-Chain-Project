package com.cco.feature.domain.port;

import com.cco.feature.domain.model.ThermalTolerance;

import java.time.Instant;
import java.util.Optional;

public interface ToleranceLookupPort {

    Optional<ThermalTolerance> findTolerance(String containerId, Instant asOf);
    // TODO FR-ONT-04, EC-MOD-05: resolve tightest as-of tolerance from ontology-service.
}

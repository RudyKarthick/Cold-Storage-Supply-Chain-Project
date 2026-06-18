package com.cco.feature.support;

import com.cco.feature.domain.model.ThermalTolerance;
import com.cco.feature.domain.port.ToleranceLookupPort;

import java.time.Instant;
import java.util.Optional;

public class FakeToleranceLookup implements ToleranceLookupPort {

    @Override
    public Optional<ThermalTolerance> findTolerance(String containerId, Instant asOf) {
        // TODO FR-ONT-04: return deterministic test tolerances once topology/domain tests are implemented.
        return Optional.of(new ThermalTolerance(-2.0, 4.0, 0.0));
    }
}

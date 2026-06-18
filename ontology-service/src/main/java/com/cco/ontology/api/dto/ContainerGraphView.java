package com.cco.ontology.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * API projection of the resolved entity graph at a specific asOf timestamp.
 * Returned by GET /containers/{id}/as-of/{ts}.
 *
 * <p>TODO FR-ONT-01: populate from ResolvedGraph domain object
 * <p>TODO FR-ONT-05: include sensor placement (SUPPLY_AIR / RETURN_AIR / PULP_PROBE) per sensor
 */
public record ContainerGraphView(
        String containerId,
        Instant asOf,
        List<SensorSummary> sensors,
        BatchSummary batch,
        CarrierSummary carrier
) {

    public record SensorSummary(String sensorId, String placement) {}
    public record BatchSummary(String batchId, String commodityClass, ThermalProfileView thermalProfile) {}
    public record CarrierSummary(String carrierId, String name) {}
}

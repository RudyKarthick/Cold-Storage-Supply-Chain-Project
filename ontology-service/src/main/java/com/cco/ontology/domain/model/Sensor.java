package com.cco.ontology.domain.model;

/**
 * An IoT sensor installed on a reefer.
 *
 * <p>TODO FR-ONT-05: placement matters for RUL — PULP_PROBE lags SUPPLY_AIR; the
 * feature-service needs to know which probe type each reading comes from (EC-MOD-05).
 */
public record Sensor(
        String sensorId,
        String containerId,
        SensorPlacement placement
) {}

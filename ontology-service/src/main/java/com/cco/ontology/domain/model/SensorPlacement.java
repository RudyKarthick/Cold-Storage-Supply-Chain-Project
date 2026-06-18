package com.cco.ontology.domain.model;

/**
 * Where the sensor probe sits inside the reefer.
 * Placement is critical for RUL accuracy: pulp temperature lags supply-air temperature,
 * so they are NOT interchangeable for thermal-dose calculations.
 *
 * <p>TODO FR-ONT-05: feature-service must query this before computing degree-hours (EC-MOD-05)
 */
public enum SensorPlacement {
    SUPPLY_AIR,
    RETURN_AIR,
    PULP_PROBE
}

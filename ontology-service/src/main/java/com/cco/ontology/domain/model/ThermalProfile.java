package com.cco.ontology.domain.model;

/**
 * Thermal handling specification for a commodity class.
 * Values are loaded from {@code thermal-profiles.yml} at startup — never hardcoded.
 *
 * <p>TODO FR-ONT-03: ThermalProfileSeedConfig loads these from config into the DB on first run
 * <p>TODO NFR-MAINT-01: thresholds change per business decision without a redeploy
 * <p>TODO FR-ONT-04: ThermalProfileService.tightest() compares profiles for mixed-load resolution
 */
public record ThermalProfile(
        CommodityClass commodityClass,
        double idealTempCelsius,
        double minTempCelsius,
        double maxTempCelsius,
        double baselineShelfLifeHours
) {

    /** Returns the more restrictive of two profiles (tightest tolerance). FR-ONT-04. */
    public ThermalProfile tighterOf(ThermalProfile other) {
        double min = Math.max(minTempCelsius, other.minTempCelsius);
        double max = Math.min(maxTempCelsius, other.maxTempCelsius);
        double shelfLife = Math.min(baselineShelfLifeHours, other.baselineShelfLifeHours);
        double ideal = Math.max(min, Math.min((idealTempCelsius + other.idealTempCelsius) / 2.0, max));
        return new ThermalProfile(
                minTempCelsius >= other.minTempCelsius ? commodityClass : other.commodityClass,
                ideal,
                min,
                max,
                shelfLife
        );
    }
}

-- Thermal profiles, keyed by commodity class.
-- Seeded from thermal-profiles.yml at startup via ThermalProfileSeedConfig (NFR-MAINT-01).
-- Values are updatable without code change — update config and restart.

CREATE TABLE IF NOT EXISTS thermal_profiles (
    commodity_class           TEXT    PRIMARY KEY,
    ideal_temp_celsius        DOUBLE PRECISION NOT NULL,
    min_temp_celsius          DOUBLE PRECISION NOT NULL,
    max_temp_celsius          DOUBLE PRECISION NOT NULL,
    baseline_shelf_life_hours DOUBLE PRECISION NOT NULL
);

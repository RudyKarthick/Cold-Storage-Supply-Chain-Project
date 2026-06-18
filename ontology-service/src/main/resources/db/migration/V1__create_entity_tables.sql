-- Reefer containers — stable identity, reused across shipments (FR-ONT-02)
CREATE TABLE IF NOT EXISTS reefer_containers (
    container_id  TEXT PRIMARY KEY,
    iso_code      TEXT NOT NULL
);

-- Sensors attached to reefers
CREATE TABLE IF NOT EXISTS sensors (
    sensor_id     TEXT PRIMARY KEY,
    container_id  TEXT NOT NULL REFERENCES reefer_containers(container_id),
    placement     TEXT NOT NULL   -- SUPPLY_AIR | RETURN_AIR | PULP_PROBE (FR-ONT-05)
);

-- Perishable batches (shipment cargo)
CREATE TABLE IF NOT EXISTS perishable_batches (
    batch_id                TEXT PRIMARY KEY,
    commodity_class         TEXT NOT NULL,
    lot_id                  TEXT,
    customs_declaration_id  TEXT
);

-- Carriers (logistics providers)
CREATE TABLE IF NOT EXISTS carriers (
    carrier_id  TEXT PRIMARY KEY,
    name        TEXT NOT NULL,
    scac_code   TEXT
);

CREATE INDEX IF NOT EXISTS idx_sensors_container ON sensors(container_id);

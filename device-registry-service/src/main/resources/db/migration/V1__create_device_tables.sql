CREATE TABLE devices (
    device_id TEXT PRIMARY KEY,
    container_id TEXT,
    carrier_id TEXT,
    registered_at TIMESTAMPTZ,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- TODO DR-IDENT-01, SEC-IOT-01: add certificate metadata table when lifecycle use cases are implemented.

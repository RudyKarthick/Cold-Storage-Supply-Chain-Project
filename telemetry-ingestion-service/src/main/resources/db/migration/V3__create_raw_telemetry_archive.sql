CREATE TABLE IF NOT EXISTS raw_telemetry_archive (
    id                BIGSERIAL PRIMARY KEY,
    raw_payload       TEXT        NOT NULL,
    received_at       TIMESTAMPTZ NOT NULL,
    device_id         TEXT,
    container_id      TEXT,
    correlation_id    TEXT,
    status            TEXT        NOT NULL,
    quarantine_reason TEXT
);

CREATE INDEX IF NOT EXISTS idx_raw_archive_received
    ON raw_telemetry_archive (received_at DESC);

CREATE INDEX IF NOT EXISTS idx_raw_archive_device
    ON raw_telemetry_archive (device_id, received_at DESC);

CREATE INDEX IF NOT EXISTS idx_raw_archive_status
    ON raw_telemetry_archive (status, received_at DESC);

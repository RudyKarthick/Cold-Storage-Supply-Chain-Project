DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_extension
        WHERE extname = 'timescaledb'
    ) THEN
        CREATE EXTENSION timescaledb;
    END IF;
END
$$;

CREATE TABLE IF NOT EXISTS readings (
    id                  BIGSERIAL,
    device_id           TEXT        NOT NULL,
    container_id        TEXT        NOT NULL,
    sequence_number     BIGINT      NOT NULL,
    device_timestamp    TIMESTAMPTZ NOT NULL,
    ingested_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    temperature_celsius DOUBLE PRECISION NOT NULL,
    relative_humidity   DOUBLE PRECISION NOT NULL,
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,
    door_open           BOOLEAN     NOT NULL DEFAULT FALSE,
    battery_voltage     DOUBLE PRECISION,
    PRIMARY KEY (id, device_timestamp)
);

SELECT create_hypertable('readings', 'device_timestamp', if_not_exists => TRUE);

CREATE INDEX IF NOT EXISTS idx_readings_container_ts
    ON readings (container_id, device_timestamp DESC);

CREATE INDEX IF NOT EXISTS idx_readings_device_ts
    ON readings (device_id, device_timestamp DESC);

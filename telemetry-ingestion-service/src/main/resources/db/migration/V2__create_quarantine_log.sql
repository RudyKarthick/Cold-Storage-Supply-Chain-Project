CREATE TABLE IF NOT EXISTS quarantine_log (
    id              BIGSERIAL PRIMARY KEY,
    device_id       TEXT        NOT NULL,
    container_id    TEXT,
    sequence_number BIGINT,
    raw_payload     JSONB       NOT NULL,
    reason          TEXT        NOT NULL,
    quarantined_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_quarantine_device
    ON quarantine_log (device_id, quarantined_at DESC);

CREATE INDEX IF NOT EXISTS idx_quarantine_reason
    ON quarantine_log (reason, quarantined_at DESC);

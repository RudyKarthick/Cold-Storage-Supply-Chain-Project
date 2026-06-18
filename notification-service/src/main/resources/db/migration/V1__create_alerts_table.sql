CREATE TABLE alerts (
    alert_id TEXT PRIMARY KEY,
    source_event_id TEXT NOT NULL,
    container_id TEXT NOT NULL,
    severity TEXT NOT NULL,
    lifecycle TEXT NOT NULL,
    reason TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    acknowledged_at TIMESTAMPTZ,
    snoozed_until TIMESTAMPTZ,
    snooze_reason TEXT
);

CREATE INDEX idx_alerts_lifecycle_created
    ON alerts (lifecycle, created_at DESC);

CREATE INDEX idx_alerts_container_created
    ON alerts (container_id, created_at DESC);

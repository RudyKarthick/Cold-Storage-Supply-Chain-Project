CREATE TABLE webhook_events (
    webhook_id TEXT PRIMARY KEY,
    container_id TEXT NOT NULL,
    carrier_id TEXT,
    event_type TEXT NOT NULL,
    payload TEXT NOT NULL,
    received_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_webhook_events_container
    ON webhook_events (container_id, received_at DESC);

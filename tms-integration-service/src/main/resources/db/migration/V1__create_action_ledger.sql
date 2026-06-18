CREATE TABLE action_ledger (
    idempotency_key TEXT PRIMARY KEY,
    action_id TEXT NOT NULL,
    container_id TEXT NOT NULL,
    carrier_id TEXT,
    action_type TEXT NOT NULL,
    status TEXT NOT NULL,
    reason TEXT,
    tms_reference TEXT,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_action_ledger_container
    ON action_ledger (container_id, occurred_at DESC);

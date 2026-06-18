CREATE TABLE decision_ledger (
    decision_id TEXT PRIMARY KEY,
    container_id TEXT NOT NULL,
    outcome TEXT NOT NULL,
    reason TEXT,
    source TEXT,
    confidence DOUBLE PRECISION NOT NULL DEFAULT 0,
    proposed_action_json TEXT,
    guardrails_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_decision_ledger_container ON decision_ledger (container_id, created_at DESC);

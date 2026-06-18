CREATE TABLE risk_transitions (
    transition_id TEXT PRIMARY KEY,
    container_id TEXT NOT NULL,
    from_level TEXT NOT NULL,
    to_level TEXT NOT NULL,
    reason TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    prediction_id TEXT
);

CREATE INDEX idx_risk_transitions_container_time
    ON risk_transitions (container_id, occurred_at DESC);

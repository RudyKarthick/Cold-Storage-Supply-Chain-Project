CREATE TABLE risk_state (
    container_id TEXT PRIMARY KEY,
    level TEXT NOT NULL,
    last_prediction_id TEXT,
    updated_at TIMESTAMPTZ NOT NULL
);

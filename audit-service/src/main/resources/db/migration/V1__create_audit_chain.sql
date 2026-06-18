-- DR-LINEAGE-01 / SEC-LLM-05: append-only audit chain. Application role should be
-- granted INSERT and SELECT only in deployed environments; no UPDATE or DELETE grants.
CREATE SEQUENCE audit_chain_sequence START WITH 1 INCREMENT BY 1;

CREATE TABLE audit_records (
    sequence_number BIGINT PRIMARY KEY DEFAULT nextval('audit_chain_sequence'),
    event_id TEXT NOT NULL UNIQUE,
    event_type TEXT NOT NULL,
    container_id TEXT,
    batch_id TEXT,
    event_timestamp TIMESTAMPTZ NOT NULL,
    payload_json TEXT NOT NULL,
    previous_hash TEXT NOT NULL,
    record_hash TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_records_container_time
    ON audit_records (container_id, event_timestamp, sequence_number);

CREATE INDEX idx_audit_records_batch_time
    ON audit_records (batch_id, event_timestamp, sequence_number);

CREATE INDEX idx_audit_records_event_type
    ON audit_records (event_type, sequence_number);

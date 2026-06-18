-- Bitemporal edges: every supply-chain relationship carries valid_from/valid_to
-- so any past state can be reconstructed as-of any timestamp (FR-ONT-01, EC-BIZ-03).
-- valid_to NULL = currently active ("open interval").

CREATE TABLE IF NOT EXISTS temporal_relations (
    id              BIGSERIAL PRIMARY KEY,
    from_id         TEXT        NOT NULL,
    to_id           TEXT        NOT NULL,
    relation_type   TEXT        NOT NULL,  -- CONTAINER_BATCH | CONTAINER_SENSOR | CONTAINER_CARRIER
    valid_from      TIMESTAMPTZ NOT NULL,
    valid_to        TIMESTAMPTZ            -- NULL = active
);

-- Primary access pattern: find edges active at a given timestamp (FR-ONT-01)
CREATE INDEX IF NOT EXISTS idx_relation_from_type_time
    ON temporal_relations (from_id, relation_type, valid_from, valid_to);

-- Mid-shipment reassignment: close the old edge, open a new one (EC-BIZ-03)
CREATE INDEX IF NOT EXISTS idx_relation_close_lookup
    ON temporal_relations (from_id, to_id, relation_type, valid_to)
    WHERE valid_to IS NULL;

-- Constraint: at most one active CONTAINER_BATCH edge per container at any time (FR-ONT-02)
CREATE UNIQUE INDEX IF NOT EXISTS uq_one_active_batch_per_container
    ON temporal_relations (from_id, relation_type)
    WHERE relation_type = 'CONTAINER_BATCH' AND valid_to IS NULL;

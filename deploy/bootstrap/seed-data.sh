#!/usr/bin/env bash
set -euo pipefail

PGHOST="${POSTGRES_HOST:-postgres}"
PGUSER="${POSTGRES_USER:-cco}"
PGPASSWORD="${POSTGRES_PASSWORD:-cco}"
export PGHOST PGUSER PGPASSWORD

CONTAINER_ID="${SMOKE_CONTAINER_ID:-container-smoke-1}"
DEVICE_ID="${SMOKE_DEVICE_ID:-device-smoke-1}"
CARRIER_ID="${SMOKE_CARRIER_ID:-carrier-smoke-1}"

echo "Seeding ontology demo graph..."
psql -v ON_ERROR_STOP=1 --dbname cco_ontology <<SQL
INSERT INTO reefer_containers(container_id, iso_code)
VALUES ('${CONTAINER_ID}', '45R1')
ON CONFLICT (container_id) DO UPDATE SET iso_code = EXCLUDED.iso_code;

INSERT INTO carriers(carrier_id, name, scac_code)
VALUES ('${CARRIER_ID}', 'Demo Carrier', 'DEMO')
ON CONFLICT (carrier_id) DO UPDATE SET name = EXCLUDED.name, scac_code = EXCLUDED.scac_code;

INSERT INTO perishable_batches(batch_id, commodity_class, lot_id, customs_declaration_id)
VALUES ('batch-smoke-1', 'SALMON', 'lot-smoke-1', 'customs-smoke-1')
ON CONFLICT (batch_id) DO UPDATE
SET commodity_class = EXCLUDED.commodity_class,
    lot_id = EXCLUDED.lot_id,
    customs_declaration_id = EXCLUDED.customs_declaration_id;

INSERT INTO temporal_relations(from_id, to_id, relation_type, valid_from, valid_to)
SELECT '${CONTAINER_ID}', 'batch-smoke-1', 'CONTAINER_BATCH', '2026-01-01T00:00:00Z', NULL
WHERE NOT EXISTS (
  SELECT 1 FROM temporal_relations
  WHERE from_id='${CONTAINER_ID}' AND to_id='batch-smoke-1'
    AND relation_type='CONTAINER_BATCH' AND valid_to IS NULL
);

INSERT INTO temporal_relations(from_id, to_id, relation_type, valid_from, valid_to)
SELECT '${CONTAINER_ID}', '${CARRIER_ID}', 'CONTAINER_CARRIER', '2026-01-01T00:00:00Z', NULL
WHERE NOT EXISTS (
  SELECT 1 FROM temporal_relations
  WHERE from_id='${CONTAINER_ID}' AND to_id='${CARRIER_ID}'
    AND relation_type='CONTAINER_CARRIER' AND valid_to IS NULL
);
SQL

echo "Seeding demo device..."
psql -v ON_ERROR_STOP=1 --dbname cco_device_registry <<SQL
INSERT INTO devices(device_id, container_id, carrier_id, registered_at, active)
VALUES ('${DEVICE_ID}', '${CONTAINER_ID}', '${CARRIER_ID}', now(), true)
ON CONFLICT (device_id) DO UPDATE
SET container_id = EXCLUDED.container_id,
    carrier_id = EXCLUDED.carrier_id,
    active = EXCLUDED.active;
SQL

echo "Seeding lightweight knowledge documents..."
psql -v ON_ERROR_STOP=1 --dbname cco_knowledge <<SQL
INSERT INTO documents(document_id, source_id, document_type, content_hash, text)
VALUES
  ('doc-smoke-salmon', 'bootstrap', 'SOP', 'smoke-salmon-v1',
   'For non-pharma salmon shipments, severe thermal risk may require expedited routing.'),
  ('doc-smoke-operator', 'bootstrap', 'RUNBOOK', 'smoke-runbook-v1',
   'Operators should verify carrier capacity before executing expedite actions.')
ON CONFLICT (source_id, content_hash) DO NOTHING;
SQL

echo "Demo seed complete."

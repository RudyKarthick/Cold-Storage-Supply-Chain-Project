#!/usr/bin/env bash
set -euo pipefail

create_database() {
  local database="$1"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
SELECT 'CREATE DATABASE ${database}'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${database}')\gexec
SQL

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$database" <<SQL
DO \$\$
BEGIN
  CREATE EXTENSION IF NOT EXISTS timescaledb;
EXCEPTION WHEN OTHERS THEN
  RAISE NOTICE 'timescaledb extension unavailable in %, continuing for services that do not need it', current_database();
END
\$\$;

DO \$\$
BEGIN
  CREATE EXTENSION IF NOT EXISTS vector;
EXCEPTION WHEN OTHERS THEN
  RAISE NOTICE 'vector extension unavailable in %, continuing for services that do not need it', current_database();
END
\$\$;
SQL
}

create_database cco_ingest
create_database cco_device_registry
create_database cco_ontology
create_database cco_knowledge
create_database cco_risk
create_database cco_agent
create_database cco_audit
create_database cco_notify
create_database cco_tms
create_database cco_mlflow

#!/usr/bin/env bash
set -euo pipefail

BAO_ADDR="${BAO_ADDR:-http://openbao:8200}"
BAO_TOKEN="${BAO_TOKEN:-dev-root-token}"
export BAO_ADDR BAO_TOKEN

bao kv put secret/cco/postgres username="${POSTGRES_USER:-cco}" password="${POSTGRES_PASSWORD:-cco}"
bao kv put secret/cco/kafka bootstrapServers="${KAFKA_BOOTSTRAP_SERVERS:-kafka:9092}"
bao kv put secret/cco/keycloak realm="${KEYCLOAK_REALM:-cco}"
bao kv put secret/cco/minio accessKey="${MINIO_ROOT_USER:-minioadmin}" secretKey="${MINIO_ROOT_PASSWORD:-minioadmin}"

echo "Seeded local OpenBao dev secrets."

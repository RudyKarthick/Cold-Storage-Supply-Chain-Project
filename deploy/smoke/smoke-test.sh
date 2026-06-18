#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${ENV_FILE:-${DEPLOY_DIR}/.env}"
COMPOSE_FILE="${COMPOSE_FILE:-${DEPLOY_DIR}/docker-compose.yml}"

if [[ ! -f "$ENV_FILE" ]]; then
  ENV_FILE="${DEPLOY_DIR}/.env.example"
fi

compose() {
  docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@"
}

env_value() {
  local key="$1"
  local fallback="$2"
  local value
  value="$(grep -E "^${key}=" "$ENV_FILE" 2>/dev/null | tail -n 1 | cut -d= -f2- || true)"
  if [[ -z "$value" ]]; then
    printf '%s' "$fallback"
  else
    printf '%s' "$value"
  fi
}

pass() {
  printf 'PASS %-32s %s\n' "$1" "${2:-}"
}

fail() {
  printf 'FAIL %-32s %s\n' "$1" "${2:-}" >&2
  exit 1
}

wait_for_topic() {
  local topic="$1"
  local needles_csv="$2"
  local label="$3"
  local timeout_seconds="${4:-120}"
  local deadline=$((SECONDS + timeout_seconds))
  local output
  IFS=',' read -r -a needles <<<"$needles_csv"

  while (( SECONDS < deadline )); do
    output="$(
      compose exec -T kafka bash -lc \
        "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic '$topic' --from-beginning --timeout-ms 4000 2>/dev/null" || true
    )"
    local matched="true"
    for needle in "${needles[@]}"; do
      if ! grep -Fq "$needle" <<<"$output"; then
        matched="false"
        break
      fi
    done
    if [[ "$matched" == "true" ]]; then
      pass "$label" "$topic matched ${needles_csv}"
      return 0
    fi
    sleep 3
  done

  fail "$label" "timed out waiting for ${needles_csv} on $topic"
}

wait_for_gateway_fleet() {
  local token="$1"
  local container_id="$2"
  local gateway_port="$3"
  local timeout_seconds="${4:-120}"
  local deadline=$((SECONDS + timeout_seconds))
  local body

  while (( SECONDS < deadline )); do
    body="$(curl -fsS -H "Authorization: Bearer ${token}" "http://localhost:${gateway_port}/api/bff/fleet" || true)"
    if grep -Fq "$container_id" <<<"$body" && grep -Eq '"riskLevel":"(WARNING|CRITICAL)"' <<<"$body"; then
      pass "gateway fleet view" "$body"
      return 0
    fi
    sleep 3
  done

  fail "gateway fleet view" "container did not reach elevated risk"
}

ensure_seed_data() {
  local container_id="$1"
  local device_id="$2"
  local carrier_id="$3"

  SMOKE_CONTAINER_ID="$container_id" \
    SMOKE_DEVICE_ID="$device_id" \
    SMOKE_CARRIER_ID="$carrier_id" \
    compose up --force-recreate -d seed-data

  local seed_container_id
  seed_container_id="$(compose ps -a -q seed-data || true)"
  if [[ -z "$seed_container_id" ]]; then
    compose logs --no-color seed-data >&2 || true
    fail "seed data" "seed-data container was not created"
  fi

  local exit_code
  exit_code="$(docker wait "$seed_container_id")"
  if [[ "$exit_code" != "0" ]]; then
    compose logs --no-color seed-data >&2 || true
    fail "seed data" "seed-data did not complete successfully"
  fi
  pass "seed data" "seeded ${container_id}/${device_id}"
}

SMOKE_RUN_ID="${SMOKE_RUN_ID:-$(date +%s)}"
CONTAINER_ID="$(env_value SMOKE_CONTAINER_ID "container-smoke-${SMOKE_RUN_ID}")"
DEVICE_ID="$(env_value SMOKE_DEVICE_ID "device-smoke-${SMOKE_RUN_ID}")"
CARRIER_ID="$(env_value SMOKE_CARRIER_ID "carrier-smoke-1")"
SMOKE_TOPIC="$(env_value SMOKE_TOPIC "reefer/${CARRIER_ID}/${CONTAINER_ID}/telemetry")"
GATEWAY_PORT="$(env_value API_GATEWAY_PORT 8080)"
KEYCLOAK_PORT="$(env_value KEYCLOAK_PORT 8081)"
KEYCLOAK_USER="$(env_value KEYCLOAK_OPERATOR_USERNAME operator)"
KEYCLOAK_PASSWORD="$(env_value KEYCLOAK_OPERATOR_PASSWORD operator)"

printf 'Running smoke test for container=%s device=%s\n' "$CONTAINER_ID" "$DEVICE_ID"

ensure_seed_data "$CONTAINER_ID" "$DEVICE_ID" "$CARRIER_ID"

timestamp="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
sequence_number="$(date +%s)"
payload="$(cat <<JSON
{
  "device_id": "${DEVICE_ID}",
  "container_id": "${CONTAINER_ID}",
  "sequence_number": ${sequence_number},
  "device_timestamp": "${timestamp}",
  "temperature": 60.0,
  "temperature_unit": "CELSIUS",
  "relative_humidity": 100.0,
  "latitude": 25.7617,
  "longitude": -80.1918,
  "door_open": true,
  "battery_voltage": 3.8
}
JSON
)"

compose exec -T mqtt mosquitto_pub -h localhost -p 1883 -t "$SMOKE_TOPIC" -m "$payload"
pass "mqtt publish" "$SMOKE_TOPIC"

wait_for_topic "reefer.telemetry.validated" "$CONTAINER_ID,$DEVICE_ID,${sequence_number}" "validated telemetry"
wait_for_topic "reefer.features" "$CONTAINER_ID,rollingTemperatureMean" "feature vector" 240
wait_for_topic "reefer.rul.predictions" "$CONTAINER_ID,pointEstimateHours" "rul prediction" 240
wait_for_topic "reefer.risk.state" "$CONTAINER_ID,CRITICAL" "risk transition"

agent_output="$(
  compose exec -T kafka bash -lc \
    "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic agent.actions.proposed --from-beginning --timeout-ms 4000 2>/dev/null; /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic agent.decisions.log --from-beginning --timeout-ms 4000 2>/dev/null" || true
)"
if grep -Fq "$CONTAINER_ID" <<<"$agent_output" && grep -Eq 'EXPEDITE|PROPOSE|DEFER_TO_HUMAN|SUPPRESS|outcome' <<<"$agent_output"; then
  pass "agent action or decision" "agent emitted container lineage"
else
  wait_for_topic "agent.decisions.log" "$CONTAINER_ID,outcome" "agent decision log" 120
fi

token_response="$(
  curl -fsS \
    -d "client_id=api-gateway" \
    -d "grant_type=password" \
    -d "username=${KEYCLOAK_USER}" \
    -d "password=${KEYCLOAK_PASSWORD}" \
    "http://localhost:${KEYCLOAK_PORT}/realms/cco/protocol/openid-connect/token"
)"
access_token="$(sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p' <<<"$token_response")"
if [[ -z "$access_token" ]]; then
  fail "keycloak token" "could not parse access token"
fi
pass "keycloak token" "operator token acquired"

wait_for_gateway_fleet "$access_token" "$CONTAINER_ID" "$GATEWAY_PORT"

echo "SMOKE TEST PASS"

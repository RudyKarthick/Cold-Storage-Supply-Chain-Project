#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVERS:-kafka:9092}"
KAFKA_TOPICS_BIN="${KAFKA_TOPICS_BIN:-/opt/kafka/bin/kafka-topics.sh}"

create_topic() {
  local topic="$1"
  local partitions="${2:-3}"
  local retention_ms="${3:-604800000}"

  "$KAFKA_TOPICS_BIN" \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions "$partitions" \
    --replication-factor 1 \
    --config "retention.ms=$retention_ms"
}

create_topic "reefer.telemetry.raw" 6 604800000
create_topic "reefer.telemetry.validated" 6 604800000
create_topic "reefer.telemetry.quarantine" 3 1209600000
create_topic "reefer.features" 6 604800000
create_topic "reefer.rul.predictions" 6 604800000
create_topic "reefer.risk.state" 6 1209600000
create_topic "device.alerts" 3 1209600000
create_topic "device.lifecycle" 3 1209600000
create_topic "agent.actions.proposed" 3 1209600000
create_topic "agent.decisions.log" 3 2592000000
create_topic "tms.actions.executed" 3 2592000000
create_topic "tms.webhooks.inbound" 3 1209600000
create_topic "notifications.outbound" 3 2592000000

"$KAFKA_TOPICS_BIN" --bootstrap-server "$BOOTSTRAP_SERVER" --list

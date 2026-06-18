# Cold Chain Optimizer Local Deployment

This directory brings the local MVP stack up with Docker Compose and proves one
synthetic telemetry event can travel through the Watch -> Warn -> Act loop.

## What Runs

- Kafka in single-broker KRaft mode
- PostgreSQL with TimescaleDB for local development. The default image is the
  lighter `timescale/timescaledb:2.17.2-pg16`; set `POSTGRES_IMAGE` to the HA
  image only on machines with enough disk.
- Valkey
- Mosquitto MQTT broker
- Keycloak with a local `cco` realm
- OpenBao in dev mode
- MinIO
- Ollama plus a model-pull init job
- MLflow with a local tracking database
- All runnable application modules present in this workspace:
  `mqtt-kafka-bridge`, `telemetry-ingestion-service`, `device-registry-service`,
  `feature-service`, `rul-service`, `risk-service`, `agent-service`,
  `tms-integration-service`, `notification-service`, `audit-service`,
  `ontology-service`, `knowledge-service`, `console-bff`, and `api-gateway`.
- Optional observability profile: Prometheus, Grafana, Loki, Tempo.

## First Run

From the repository root:

```bash
cp deploy/.env.example deploy/.env
mvn -DskipTests package
docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d --build
docker compose --env-file deploy/.env -f deploy/docker-compose.yml ps
```

Have at least 25 GB free before the first Docker run. Docker Desktop can fail
or corrupt partial image pulls when the host is nearly full.

The Java Dockerfiles mostly copy already-built jars from each module `target/`
directory. Run the Maven package command first unless every service jar is
already present.

To include observability:

```bash
docker compose --profile observability --env-file deploy/.env -f deploy/docker-compose.yml up -d --build
```

## Smoke Test

Run:

```bash
bash deploy/smoke/smoke-test.sh
```

The script:

1. Ensures demo seed data exists.
2. Publishes one over-temperature JSON telemetry payload to MQTT topic
   `reefer/carrier-smoke-1/container-smoke-1/telemetry`.
3. Verifies the event appears on:
   - `reefer.telemetry.validated`
   - `reefer.features`
   - `reefer.rul.predictions`
   - `reefer.risk.state`
   - `agent.actions.proposed` or `agent.decisions.log`
4. Gets a Keycloak token for the local `operator` user.
5. Calls `GET /api/bff/fleet` through `api-gateway` and checks the demo
   container is visible at elevated risk.

Expected successful ending:

```text
SMOKE TEST PASS
```

## Useful Commands

List topics:

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml exec kafka \
  /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
```

Tail one topic:

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml exec kafka \
  /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:9092 \
  --topic reefer.risk.state \
  --from-beginning
```

Get a local operator token:

```bash
curl -s \
  -d client_id=api-gateway \
  -d grant_type=password \
  -d username=operator \
  -d password=operator \
  http://localhost:8081/realms/cco/protocol/openid-connect/token
```

Tear down:

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml down
```

Remove volumes too:

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml down -v
```

## Local-Only Settings

For the smoke test, `risk-service` is configured with a lower effective bar:

- `CCO_RISK_REQUIRED_BREACH_COUNT=1`
- `CCO_RISK_WARNING_THRESHOLD_HOURS=200`
- `CCO_RISK_CRITICAL_THRESHOLD_HOURS=100`

That makes one synthetic event produce a visible transition. Production-like
thresholds should restore the defaults in `risk-service/src/main/resources/application.yml`.

OpenBao is dev mode and Keycloak uses a public local client. Do not reuse these
settings outside local development.

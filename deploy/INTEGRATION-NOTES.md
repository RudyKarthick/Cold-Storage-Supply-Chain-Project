# Integration Notes

## Gaps Found And Resolved

- Full-stack startup exposed Postgres connection exhaustion. With the default
  HikariCP pool size of 10, roughly 11 Spring services can reserve about 110
  database connections before Flyway/admin sessions are counted, while the
  default Postgres limit is 100. Late services then failed with
  `FATAL: sorry, too many clients already`, leaving downstream services in
  `Created` or `Exited(1)`.
  Fixed both sides for local compose:
  - Postgres starts with `max_connections=300` and `shared_buffers=256MB`.
  - Java services inherit `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=5` and
    `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=2` from `.env`.
  - Local connection budget: 11 database-backed Spring services x 5 max pool =
    55 possible Hikari connections. Add roughly 15 temporary/admin sessions for
    Flyway, psql seed jobs, MLflow, and manual inspection, and the expected
    local ceiling is about 70. That leaves about 230 spare slots under
    `POSTGRES_MAX_CONNECTIONS=300`.

- The same startup run showed Kafka consumer rebalance churn because crashing
  services repeatedly joined and left consumer groups. The root cause was the
  database startup failure above, but compose now also uses stricter dependency
  gates:
  - app services wait for healthy Kafka, Postgres, Valkey, and completed
    `kafka-topic-init` where relevant;
  - services that require seeded graph data wait for `seed-data`;
  - RUL waits for `mlflow-seed`;
  - agent/knowledge wait for `ollama-init`;
  - the Java actuator healthcheck start period is 75 seconds so slow JVM
    startups are not marked unhealthy prematurely.

- `notification-service` was healthy as an application but failed local
  actuator health because Spring Boot's mail health indicator tried to connect
  to `localhost:1025` and no SMTP container is part of this local compose. The
  compose profile disables only `management.health.mail.enabled`; SMTP delivery
  configuration remains in the service for deployments that provide a mail
  server.

- `feature-service` had a production adapter gap: `OntologyToleranceAdapter`
  always returned `Optional.empty()`. In the whole system, that meant validated
  telemetry would be consumed but never converted into `reefer.features`.
  Fixed by implementing the adapter against `ontology-service`'s
  `/containers/graph-query` endpoint.

- `mqtt-kafka-bridge` publishes raw MQTT payloads as bytes, while
  `telemetry-ingestion-service` only accepted `String`, `Map`, `Reading`, or
  Avro-like objects. Added byte-array handling in ingestion so UTF-8 MQTT JSON
  can be parsed.

- `agent-service` uses `StringRedisTemplate` but its `application.yml` does not
  expose `VALKEY_HOST`. Compose provides `SPRING_DATA_REDIS_HOST=valkey` and
  `SPRING_DATA_REDIS_PORT=6379` for it.

- `feature-service` requires ontology data to resolve thermal tolerances before
  it emits feature vectors. `deploy/bootstrap/seed-data.sh` seeds a demo
  container, carrier, batch, and active temporal relations directly into the
  ontology database because no write API exists yet.

- A single telemetry event cannot naturally satisfy the production risk breach
  count and elapsed thermal-dose assumptions. Compose overrides local smoke-test
  risk thresholds and breach count so one over-temperature event is enough to
  prove Watch -> Warn -> Act wiring.

- The smoke path also exposed an event-shape mismatch between
  `feature-service` and `rul-service`: feature-service emits its Java record
  fields in camelCase, while RUL's Pydantic input schema historically accepted
  only snake_case. RUL now accepts both shapes at its boundary so the existing
  feature producer can drive `reefer.rul.predictions` without changing feature
  computation logic.

- The presentation originally said "16 microservices", but this workspace
  currently contains 14 backend application services in compose: 13 Java/Spring
  services plus the Python `rul-service`. The React console is a separate
  frontend app under `web/console`, not a backend microservice.

- The initially selected `ghcr.io/mlflow/mlflow:v2.19.0` image was denied by
  the registry during local pull. Compose now runs MLflow from `python:3.12-slim`
  and installs `mlflow==2.19.0` at container startup. This is slower, but avoids
  a private or unavailable registry image for local bootstrap.

## Topic Catalog From Code

- `reefer.telemetry.raw`
- `reefer.telemetry.validated`
- `reefer.telemetry.quarantine`
- `reefer.features`
- `reefer.rul.predictions`
- `reefer.risk.state`
- `device.alerts`
- `device.lifecycle`
- `agent.actions.proposed`
- `agent.decisions.log`
- `tms.actions.executed`
- `tms.webhooks.inbound`
- `notifications.outbound`

## Remaining Risks

- The compose file assumes Java service jars are packaged before image build for
  modules whose Dockerfiles copy from `target/`.
- `rul-service` currently uses its conservative runtime baseline model; the
  MLflow seed script documents champion registration as a future training
  pipeline task.
- MLflow startup installs Python packages on first run, so it requires network
  access and is slower than a prebuilt internal image.
- Knowledge bootstrap inserts lightweight documents but does not precompute
  chunks. Runtime retrieval still depends on Ollama embeddings.
- The stack has been wired and statically validated here. Full `docker compose
  up` may still expose image-tag or host-resource issues on a specific machine.

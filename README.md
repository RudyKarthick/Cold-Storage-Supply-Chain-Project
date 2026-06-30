# Cold Chain Optimizer

Release candidate: `v1.0-mvp` (also recorded in [VERSION](VERSION))

Cold Chain Optimizer is a local, event-driven MVP for monitoring refrigerated shipments, predicting cold-chain risk, surfacing operator alerts, and proposing governed expedite actions.

This repository is intentionally framed as an engineering MVP, not a production system. V1 proves the `Watch -> Warn -> Act` architecture with synthetic/demo telemetry and a local Docker Compose stack.

## V1 MVP Scope

- MQTT-to-Kafka bridge for reefer telemetry.
- Telemetry validation, unit canonicalization, deduplication, quarantine, raw archive, and hot reading persistence.
- Time-bounded ontology for containers, batches, carriers, sensors, thermal profiles, and as-of graph lookup.
- Kafka Streams feature engineering for cumulative thermal-dose/RUL inputs.
- Python RUL serving endpoint with deterministic fallback behavior, cold-start handling, OOD commodity fallback, uncertainty bands, and irreversibility guard.
- Risk state service with hysteresis/debounce and telemetry-lost escalation.
- Notification service with alert lifecycle, delivery receipt persistence, acknowledge, and snooze.
- Agent service with kill switch, prompt-injection boundary, HITL gate, tool allow-list, loop breaker, deterministic fallback, decision ledger, and proposed-action publishing.
- TMS integration anti-corruption layer with idempotency, server-side validation, expedite/rollback endpoints, webhook ingestion, and executed-action publishing.
- Audit service with hash-chained records and lineage query surface.
- Knowledge service with pgvector-backed document ingestion/retrieval and copilot endpoint.
- API Gateway and console BFF.
- React operator console with fleet map, container detail, alert queue, HITL approval controls, and kill-switch page.

## Repository Shape

- 13 Java/Spring backend services.
- 1 Python/FastAPI `rul-service`.
- 2 shared Java libraries under `libs/`.
- 1 React/Vite console app under `web/console`.
- Local orchestration under `deploy/`.

## Verification

Fast checks:

```bash
mvn test
(cd rul-service && ./.venv/bin/python -m pytest -q)
(cd web/console && npm run build)
```

Full integration verification requires Docker/Testcontainers:

```bash
mvn verify
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d
ENV_FILE=deploy/.env.example deploy/smoke/smoke-test.sh
```

The release audit on June 30, 2026 verified unit/topology/Python/frontend build paths locally. Full Maven `verify` was blocked because Docker/Testcontainers could not find a Docker environment on this machine.

## Release Documents

- [MVP_AUDIT.md](MVP_AUDIT.md)
- [RELEASE_NOTES.md](RELEASE_NOTES.md)
- [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md)
- [CHANGELOG.md](CHANGELOG.md)
- [PRESENTATION_VALIDATION.md](PRESENTATION_VALIDATION.md)

## V2 Boundary

Do not treat V1 as cloud-deployed, horizontally scaled, load-tested, real-telemetry-integrated, or ML-validated. Those are V2+ concerns unless explicitly listed as implemented and verified in the release documents.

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

Fast no-Docker checks:

```bash
./scripts/test-fast.sh
```

This runs the validated local fast lane:

- `mvn test`
- RUL service `pytest`
- incident replay unit/regression tests
- telemetry simulator unit tests
- console Vitest component tests
- console TypeScript/Vite production build

It does not run Docker Compose, Testcontainers-backed integration tests, smoke tests, image builds,
or full-stack MQTT/Kafka/Postgres verification.

No-Docker V2 local smoke test:

```bash
./scripts/smoke-v2-local.sh
```

This release-style local smoke runs `scripts/test-fast.sh`, dry-runs the basic replay scenario,
dry-runs the temperature-excursion simulator, and dry-runs replay of the simulator normal-journey
fixture. It does not publish to MQTT, start backend services, require Keycloak, or replace
Docker/Testcontainers verification. Use [docs/V2_SMOKE_TEST_REPORT.md](docs/V2_SMOKE_TEST_REPORT.md)
to record smoke results.

No-Docker local benchmark report:

```bash
./scripts/benchmark-v2-local.sh
```

This measures approximate local runtime for the fast lane, local smoke workflow, replay dry-run,
simulator dry-run, simulator JSON generation, and console production build. Results are written to
[docs/V2_PERFORMANCE_REPORT.md](docs/V2_PERFORMANCE_REPORT.md). These timings are local
development evidence only and are not production throughput, Docker, or Testcontainers benchmarks.

V2 release validation docs:

- [docs/V2_RELEASE_CHECKLIST.md](docs/V2_RELEASE_CHECKLIST.md) tracks no-Docker validation, local
  mock frontend checks, replay/simulator checks, RUL/model boundaries, analytics/copilot checks,
  contracts, benchmark evidence, limitations, Docker status, and the final release decision.
- [docs/V2_DOCKER_VERIFICATION_PLAN.md](docs/V2_DOCKER_VERIFICATION_PLAN.md) defines the separate
  Docker/Testcontainers verification plan. Docker verification remains `NOT YET RUN` until those
  commands are executed and recorded.
- [docs/V2_PRESENTATION_STORYLINE.md](docs/V2_PRESENTATION_STORYLINE.md) provides the recommended
  V2 demo/presentation narrative and explicit wording boundaries for mock modes, Copilot grounding,
  analytics limitations, and production-readiness claims.

For no-Docker console browser testing without Keycloak or backend services, run the frontend with
the dev-only mock auth and mock API flags:

```bash
cd web/console
VITE_AUTH_MODE=mock VITE_API_MODE=mock npm run dev
```

Mock auth/API are not the default and do not change backend authentication or backend behavior.
For dynamic local-only mock data, add `VITE_MOCK_LIVE=true`; the console will show a
`Live Mock Simulation` badge and periodically advance local frontend mock state without calling
backend services or streaming from a real broker.
In live mock mode, local approval can also drive a simulated corrective-action recovery loop from
critical risk back to safe and resolve the local mock alert.
See [docs/V2_LOCAL_DYNAMIC_MOCK_AUDIT.md](docs/V2_LOCAL_DYNAMIC_MOCK_AUDIT.md) for the boundary
between frontend mock simulation and behavior that still requires Docker/full-stack verification.

The Copilot UI displays upstream answers as returned by the BFF/knowledge-service. Answers without
citations or sources are explicitly labeled ungrounded/unverified and should not be presented as
grounded RAG evidence.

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

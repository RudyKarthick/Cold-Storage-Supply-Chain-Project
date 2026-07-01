# V2 Release Checklist

Use this checklist before tagging a V2 release candidate. Keep evidence honest: mark an item complete only after running the command or manually verifying the behavior on the target branch and commit.

## Git Branch And Commit

- [ ] Branch is `v2-development`.
- [ ] Working tree reviewed with `git status --short`.
- [ ] Release candidate commit recorded:

```bash
git rev-parse --short HEAD
git branch --show-current
```

Branch:

Commit:

## No-Docker Validation

- [ ] Fast local validation passed:

```bash
./scripts/test-fast.sh
```

Expected coverage:

- Maven unit tests, including console-bff contract tests.
- RUL pytest suite.
- replay unit/regression tests.
- simulator unit tests.
- console Vitest component tests.
- console TypeScript/Vite production build.

Result:

## Frontend Localhost Mock Validation

- [ ] Console starts locally without Keycloak or backend services:

```bash
cd web/console
VITE_AUTH_MODE=mock VITE_API_MODE=mock npm run dev
```

- [ ] Open `http://localhost:5173`.
- [ ] `Mock Auth / Local Dev` indicator is visible.
- [ ] `Mock API / Local Dev` indicator is visible.
- [ ] Fleet map renders mock containers.
- [ ] Alerts render and mock acknowledge/snooze visibly updates UI state.
- [ ] Agent decisions render and mock approve/reject visibly updates UI state.
- [ ] Kill switch mock toggle visibly updates UI state.
- [ ] Analytics page renders mock KPI/enrichment sections.
- [ ] Copilot page renders mock response and context status.

Result:

## Replay / Simulator Validation

- [ ] V2 no-Docker smoke passed:

```bash
./scripts/smoke-v2-local.sh
```

- [ ] Replay dry-run did not publish to MQTT.
- [ ] Simulator dry-run did not require backend services.
- [ ] Simulator-generated fixture replay dry-run passed.
- [ ] Smoke result recorded with `docs/V2_SMOKE_TEST_REPORT.md`.

Result:

## RUL Training / Model Validation

- [ ] RUL tests passed as part of `scripts/test-fast.sh`.
- [ ] Offline training scaffold still documented as not wired into production inference.
- [ ] Deterministic fallback remains the default runtime behavior.
- [ ] Model loading remains disabled by default.
- [ ] Model health endpoint documentation does not expose internal paths.
- [ ] MLflow logging remains optional and does not require Docker for local training.

Result:

## Analytics / Copilot Validation

- [ ] Analytics BFF tests passed through Maven.
- [ ] Analytics console component tests passed through Vitest.
- [ ] Ontology enrichment remains best-effort and does not invent linkage data.
- [ ] Copilot BFF tests passed through Maven.
- [ ] Copilot console component tests passed through Vitest.
- [ ] BFF does not invent copilot answers.
- [ ] Knowledge-service context limitation remains documented.

Result:

## Contract Tests

- [ ] Console-facing BFF contract tests passed through `mvn test`.
- [ ] Contract fixtures reviewed under `console-bff/src/test/resources/contracts/`.
- [ ] Contracts remain permissive for additive fields.
- [ ] Upstream-unavailable fallback/null behavior remains documented.

Result:

## Performance Benchmark

- [ ] Local no-Docker benchmark generated:

```bash
./scripts/benchmark-v2-local.sh
```

- [ ] Report reviewed:

```text
docs/V2_PERFORMANCE_REPORT.md
```

- [ ] Report states that timings are local no-Docker evidence only.
- [ ] No production throughput, latency, Docker, or Testcontainers performance claim is made.

Result:

## Documentation Review

- [ ] `README.md` updated.
- [ ] `CHANGELOG.md` updated.
- [ ] `V2_IMPLEMENTATION_PLAN.md` updated.
- [ ] Service READMEs updated for changed behavior.
- [ ] `docs/V2_SMOKE_TEST_REPORT.md` available.
- [ ] `docs/V2_PERFORMANCE_REPORT.md` available.
- [ ] `docs/V2_DOCKER_VERIFICATION_PLAN.md` available.
- [ ] Known limitations still distinguish local/no-Docker evidence from full-stack Docker evidence.

Result:

## Known Limitations

- [ ] Docker/Testcontainers verification status is still explicit.
- [ ] Local benchmark is not production performance testing.
- [ ] Replay/simulator dry-runs do not publish to real MQTT.
- [ ] Mock auth/API modes are dev-only and not defaults.
- [ ] RUL model loading remains experimental, local, and disabled by default.
- [ ] Offline RUL training artifacts are not automatically served in production inference.
- [ ] Analytics ontology enrichment is limited by existing decision-to-ontology linkage fields.
- [ ] Copilot context enrichment is limited by the current knowledge-service request contract.

Result:

## Docker / Testcontainers Verification

Status: **NOT YET RUN**

Docker/Testcontainers verification is required before tagging `v2.0` if the release notes or presentation will claim full-stack validation.

Use the companion plan:

```text
docs/V2_DOCKER_VERIFICATION_PLAN.md
```

Suggested command sequence:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml build
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d
mvn verify
ENV_FILE=deploy/.env.example deploy/smoke/smoke-test.sh
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml logs --tail=200
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml down
```

Do not change status from `NOT YET RUN` unless these checks are actually executed and results are recorded.

Result:

## Final Release Decision

- [ ] Safe to tag V2 release candidate.
- [ ] Safe to tag final `v2.0`.
- [ ] Not safe to tag; blockers listed below.

Decision:

Blockers:

Required follow-up:

# V2 Roadmap

This roadmap starts after the `v1.0-mvp` tag. It must not be read back into V1 release scope.

## V2 Critical Work

- Run and record full Docker-backed verification:
  - `mvn verify`
  - local Docker Compose startup
  - `deploy/smoke/smoke-test.sh`
- Replace presentation claims with the wording in `PRESENTATION_VALIDATION.md` before any external demo.
- Integrate at least one realistic telemetry source or replay dataset beyond synthetic smoke data.
- Implement real RUL model training/export/promotion:
  - per-commodity training data pipeline
  - ONNX or equivalent model artifact
  - MLflow registration
  - documented champion/challenger gate
- Replace placeholder map coordinates with real BFF-exposed telemetry coordinates.
- Add fleet-wide agent decision-log API/BFF/console support.
- Define and verify baseline latency and throughput targets for the MVP path.
- Decide and document the production deployment target for the next release branch.

## V2 Recommended Work

- Add schema-registry compatibility tests for event DTOs and Kafka boundaries.
- Add broker-restart and reconnect smoke evidence for `mqtt-kafka-bridge`.
- Add dedicated sequence-gap event topic or operator-visible gap surface.
- Add operational dashboards for ingest rate, lag, quarantine count, risk transitions, agent decisions, and TMS failures.
- Add explicit TTL and stale-key monitoring for Valkey counters and idempotency keys.
- Migrate notification TMS event handling fully to shared `libs/cco-events`.
- Add test/report automation that separates Docker-required tests from non-Docker checks.
- Add console-side regression tests for fleet, alerts, approvals, and kill-switch flows.
- Fix local Node tooling so `npm run build` works without bypassing Homebrew Node.

## V3/Future Work

- Device certificate lifecycle:
  - certificate persistence
  - rotation
  - revocation
  - broker ACL automation
- Carrier SMS or driver-app push integration.
- Customs/CBP, WMS, labor calendar, and dock feasibility integrations.
- Corridor-level multi-load optimization.
- Cost-aware dispatch slot allocation.
- Multi-tenant SaaS isolation and tenant-aware RBAC.
- Replay-mode UI for audit, insurance, and post-mortems.
- Production outbox pattern and stronger cross-service delivery guarantees.
- Model drift monitoring and scheduled retraining.
- Formal GxP validation package for regulated pharma decisions.
- Managed-cloud deployment profile with signed images, SBOM, and supply-chain security gates.

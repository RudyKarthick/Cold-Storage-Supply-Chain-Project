# Changelog

## v2-development - Unreleased

### Added

- Read-only `GET /agent/decisions` endpoint in `agent-service` for paginated decision ledger browsing with basic filters.
- BFF pass-through endpoint `GET /api/bff/agent/decisions`.
- Operator console decision-center table backed by the existing agent decision ledger.
- Non-Docker unit/pass-through tests for the first fleet-wide decision center slice.
- Minimal incident replay runtime slice with `temp-excursion-basic` scenario, MQTT replay runner, dry-run mode, and non-Docker parser/validation tests.

### Changed

- Updated V2 planning and service documentation to mark read-only decision browsing as implemented and keep audit-lineage/detail work scoped as follow-up.
- Updated incident replay documentation to distinguish the implemented local runner from deferred replay lineage, UI, and Docker smoke proof.

## v1.0-mvp - 2026-06-30

### Added

- Top-level V1 MVP release documentation.
- MVP audit, known limitations, release notes, and presentation validation documents.
- `VERSION` marker for `v1.0-mvp`.
- Ontology integration assertions for as-of graph lookup, carrier reassignment, config-seeded thermal profile lookup, and mixed-load tightest tolerance.
- Flat ontology resolver unit tests so Surefire executes the FR-ONT-01/02 and EC-BIZ-03 assertions.

### Changed

- Updated stale service READMEs for `agent-service`, `device-registry-service`, `feature-service`, and `web/console`.
- Corrected integration notes to state the repository has 14 backend application services in compose, not 16 microservices.
- Removed misleading stale "TODO implement" comments from implemented ontology service/controller paths.

### Verified

- Java unit/topology tests with `mvn test`.
- Ontology test compilation/unit path with `mvn -pl ontology-service -am test`.
- Python RUL tests with `./.venv/bin/python -m pytest -q`.
- React console production build using a working NVM Node binary.

### Known Issues

- Full Docker/Testcontainers `mvn verify` was not completed in this audit because Docker was unavailable.
- `npm run build` uses the Homebrew Node on this machine, which fails due to a missing ICU library; the same build passes with NVM Node.
- Real RUL model training/promotion remains V2/production-hardening work.

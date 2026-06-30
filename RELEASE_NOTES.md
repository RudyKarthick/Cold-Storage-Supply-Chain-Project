# Release Notes: v1.0-mvp

Date: June 30, 2026

## Release Type

Engineering MVP release candidate. This is not a production release.

## Implemented

- Event-driven `Watch -> Warn -> Act` backend across Kafka topics.
- MQTT telemetry bridge.
- Telemetry validation, canonicalization, deduplication, quarantine, archive, and hot persistence.
- Time-bounded ontology and config-seeded thermal profiles.
- Kafka Streams feature engineering.
- RUL prediction service with fallback model behavior and uncertainty output.
- Risk state machine with hysteresis/debounce and telemetry-lost escalation.
- Device shadow and liveness service.
- Notification alert lifecycle.
- Governed agent action proposal flow.
- TMS anti-corruption layer with idempotent action execution.
- Hash-chained audit service.
- RAG/knowledge service.
- API gateway, console BFF, and React operator console.
- Local Docker Compose stack and smoke-test script.

## Verified In This Audit

- Java unit/topology test path passed with `mvn test` (160 Surefire tests, 0 failures/errors/skips).
- Ontology domain tests execute real assertions; the previously zero-count resolver test now runs 9 tests.
- Python RUL tests passed with `./.venv/bin/python -m pytest -q`.
- React console production build passed when using the working NVM Node binary.

## Not Verified In This Audit

- Docker/Testcontainers integration test suite, because Docker was unavailable.
- End-to-end Docker Compose smoke test, because Docker was unavailable.
- p95 alert latency, throughput, and reconnect-storm behavior.
- Real customer telemetry ingestion.
- Real trained commodity-specific RUL model artifact.

## Known Limitations

See [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Recommended Tag

`v1.0-mvp`

The repository also includes a `VERSION` file with this value. Tag only after accepting this release as a local, honest MVP with the documented limitations.

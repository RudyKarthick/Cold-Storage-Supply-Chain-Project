# Incident Replay

Status: first minimal runtime slice.

Incident replay is a V2 capability for deterministic local reruns of cold-chain incidents through the existing Watch -> Warn -> Act architecture. The first implementation exercises the same boundary as device telemetry: MQTT into `mqtt-kafka-bridge`, then the existing Kafka/event pipeline.

Implemented now:

- `deploy/replay/scenarios/temp-excursion-basic.json`
- `deploy/replay/replay_runner.py`
- non-Docker parser/validation tests under `deploy/replay/tests`

Not implemented yet:

- Docker-backed replay smoke verification.
- Replay run persistence beyond script output.
- Event-schema propagation of `replayRunId`.
- Replay UI or audit-lineage comparison.

## Goals

- Reproduce known incident scenarios with deterministic inputs.
- Preserve normal runtime behavior for telemetry, RUL, risk, and agent decisions.
- Make replay runs traceable without claiming production-grade audit replay.
- Provide fixtures for regression testing and demos beyond the single smoke-test event.

## Scenario File Format

Use JSON for single-scenario files. NDJSON can be added later for very large scenarios, but the first slice should stay simple and reviewable.

Path convention:

```text
deploy/replay/scenarios/<scenario-id>.json
```

Current schema:

```json
{
  "schemaVersion": "replay-scenario/v1",
  "scenarioId": "temp-excursion-basic",
  "name": "Basic temperature excursion",
  "description": "One container moves from safe telemetry into a sustained over-temperature condition.",
  "metadata": {
    "commodityClass": "SALMON",
    "containerId": "container-replay-1",
    "deviceId": "device-replay-1",
    "carrierId": "carrier-replay-1",
    "expectedOutcome": "risk-warning-or-critical"
  },
  "publish": {
    "entrypoint": "mqtt",
    "topicTemplate": "reefer/{carrierId}/{containerId}/telemetry",
    "timeMode": "relative",
    "defaultIntervalMs": 1000
  },
  "events": [
    {
      "offsetMs": 0,
      "sequenceNumber": 1,
      "temperature": 2.0,
      "temperatureUnit": "CELSIUS",
      "relativeHumidity": 85.0,
      "latitude": 25.7617,
      "longitude": -80.1918,
      "doorOpen": false,
      "batteryVoltage": 3.9
    },
    {
      "offsetMs": 60000,
      "sequenceNumber": 2,
      "temperature": 8.0,
      "temperatureUnit": "CELSIUS",
      "relativeHumidity": 91.0,
      "latitude": 25.7717,
      "longitude": -80.1818,
      "doorOpen": true,
      "batteryVoltage": 3.8
    }
  ],
  "expectations": {
    "validatedTelemetry": true,
    "featureVector": true,
    "rulPrediction": true,
    "riskTransition": ["WARNING", "CRITICAL"],
    "agentDecision": true
  }
}
```

## Required Replay Metadata

Every replay run should have metadata separate from the static scenario file:

- `replayRunId`: unique ID generated at execution time.
- `scenarioId`: stable scenario identifier from the file.
- `scenarioVersion`: optional version string when fixtures evolve.
- `startedAt`: run start timestamp.
- `operator`: local user or script identity that launched the replay.
- `entrypoint`: initially `mqtt`.
- `containerId`, `deviceId`, `carrierId`: resolved IDs used for publication.
- `seed`: optional deterministic random seed if later scenarios synthesize jitter.
- `timeMode`: `relative` for first implementation; `absolute` can be added later.

The first implementation keeps this metadata in script output. Event schema changes are deferred until the team decides how replay identity must appear in audit lineage.

## System Entry Point

Replay events enter through MQTT:

```text
reefer/{carrierId}/{containerId}/telemetry
```

Reasoning:

- It uses the same ingress boundary as the local smoke test.
- It exercises `mqtt-kafka-bridge`, telemetry validation, feature computation, RUL, risk, agent decisioning, notifications, audit, BFF, and console projections.
- It avoids a special Kafka-only path that could bypass device-ingress behavior.

Kafka publication may be useful later for targeted service tests, but it should not be the default incident replay path.

## Replay Run ID Propagation

No event schema changes are made in this slice.

V2 approach:

1. First implementation: include `replayRunId` in runner output only.
2. Follow-up proposal: add a non-breaking metadata/envelope field to telemetry ingress and downstream events, or add a dedicated replay registry that maps emitted event IDs back to a replay run.
3. Audit integration: once event metadata is agreed, expose replay lineage in `audit-service` and `console-bff`.

Until schema changes are implemented, replay verification should correlate by generated `containerId`, `deviceId`, `sequenceNumber`, and run timestamps.

## Minimal First Scenario

The first scenario is `temp-excursion-basic`:

- One seeded container, device, carrier, and salmon batch.
- Two or three telemetry events:
  - safe baseline reading,
  - over-temperature reading,
  - optional continued excursion reading.
- Publish through MQTT with relative timing.
- Expected outputs:
  - valid telemetry appears on `reefer.telemetry.validated`,
  - feature vector appears on `reefer.features`,
  - RUL prediction appears on `reefer.rul.predictions`,
  - risk transition appears on `reefer.risk.state`,
  - agent decision appears on `agent.decisions.log` or action proposal topic.

This scenario should be deliberately close to `deploy/smoke/smoke-test.sh`, but file-driven and repeatable.

## Run

Validate and print MQTT payloads without Docker:

```bash
python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/temp-excursion-basic.json \
  --dry-run \
  --no-wait \
  --replay-run-id replay-local-1
```

Publish to a local MQTT broker:

```bash
python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/temp-excursion-basic.json \
  --mqtt-host localhost \
  --mqtt-port 1883
```

The published core telemetry payload intentionally does not include `replay_run_id`.

## Tests Required

Non-Docker tests:

- Scenario JSON parser/validator tests.
- Required metadata validation tests.
- Topic rendering tests for MQTT topic templates.
- Dry-run test that converts scenario events into publishable MQTT payloads.
- Golden-output tests for deterministic ordering and generated timestamps.

Run:

```bash
python3 -m unittest discover -s deploy/replay/tests
```

Docker-required tests:

- Replay smoke test through MQTT and the full local Compose stack.
- Topic expectation checks similar to `deploy/smoke/smoke-test.sh`.
- Optional BFF check that replay container appears in fleet state.
- Later audit-lineage check once replay metadata propagation exists.

## Files And Services Likely Affected

Documentation and fixtures:

- `deploy/replay/README.md`
- `deploy/replay/scenarios/*.json`
- `deploy/README.md`
- `V2_IMPLEMENTATION_PLAN.md`
- `KNOWN_LIMITATIONS.md`

Future runner implementation:

- `deploy/replay/replay_runner.py`
- `deploy/smoke/smoke-test.sh` if shared helpers are extracted.
- `deploy/bootstrap/seed-data.sh` if replay-specific seed data is needed.

Runtime services exercised but not changed by the first implementation:

- `mqtt-kafka-bridge`
- `telemetry-ingestion-service`
- `feature-service`
- `rul-service`
- `risk-service`
- `agent-service`
- `notification-service`
- `audit-service`
- `console-bff`
- `web/console`

Event schema changes are explicitly deferred until a separate proposal is reviewed.

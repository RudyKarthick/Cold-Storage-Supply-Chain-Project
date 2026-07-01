# risk-service

`risk-service` fuses RUL predictions and device alerts into the canonical
container risk state: `SAFE`, `WARNING`, or `CRITICAL`.

It consumes:

- `reefer.rul.predictions`
- `device.alerts`

It produces:

- `reefer.risk.state`

Only state transitions are published. Repeated readings that keep a container in
the same level do not emit downstream events.

## Behavior

- Hysteresis requires repeated RUL breaches before escalation.
- Recovery debounce requires repeated in-range predictions before de-escalation.
- Wide RUL uncertainty bands use an earlier warning threshold.
- Published transitions include deterministic explanation metadata covering threshold crossings,
  hysteresis counters, uncertainty widening, recovery counters, confidence source, and rule IDs.
- `TELEMETRY_LOST` device alerts force an immediate `CRITICAL` transition.
- `predictionId` is used as an idempotency key so duplicate predictions do not
  emit duplicate transition events.
- Current state is stored in Postgres for query access by the BFF.
- Breach counters and idempotency keys are stored in Valkey.

## Run

```bash
mvn clean verify
```

Run only the risk service from the repository root:

```bash
mvn -pl risk-service clean verify
```

## Tests

- `RiskEvaluatorTest` covers pure state-machine behavior.
- Risk explanation assertions cover RUL breach, uncertainty widening, and recovery transitions.
- `TelemetryLostHandlerTest` covers immediate telemetry-loss escalation.
- `RiskPipelineIT` covers Kafka + Postgres + Valkey integration.

## Current Limitations

- Payloads are JSON DTOs for the MVP; schema registry compatibility is not yet tested.
- Risk explanations describe deterministic rule behavior only. They are not model attribution and do
  not change escalation or recovery logic.
- Counter storage is per-container in Valkey; a future production pass should add
  explicit TTL and operational dashboards for stale counter keys.

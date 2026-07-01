# Telemetry Simulator

Status: first V2 simulator slice.

The simulator generates deterministic synthetic telemetry compatible with the existing reefer telemetry payload shape. It is intended to feed later incident replay, ML training datasets, replay regression tests, and demonstrations.

It does not change runtime business logic, event schemas, RUL, risk, agent decisions, or guardrails.

## Supported Scenarios

- `normal-journey`: GPS movement with stable temperature and humidity.
- `temperature-excursion`: gradual temperature rise followed by thermal recovery.
- `door-open-event`: temporary temperature increase while `door_open` is true.
- `telemetry-loss`: missing telemetry interval, then resumed publishing.
- `duplicate-mqtt-messages`: duplicate payload with repeated sequence number.
- `out-of-order-messages`: timestamp ordering anomaly.

Scenario notes live under `deploy/simulator/scenarios/`.

## Event Shape

Generated events only use fields already accepted by the existing telemetry path:

```json
{
  "device_id": "device-sim-1",
  "container_id": "container-sim-1",
  "sequence_number": 1,
  "device_timestamp": "2026-06-30T12:00:00Z",
  "temperature": 2.0,
  "temperature_unit": "CELSIUS",
  "relative_humidity": 85.0,
  "latitude": 25.7617,
  "longitude": -80.1918,
  "door_open": false,
  "battery_voltage": 3.9
}
```

No simulator-specific metadata is added to core telemetry events.

## Run

Print a deterministic dry run:

```bash
python3 deploy/simulator/simulator.py \
  --scenario temperature-excursion \
  --seed 42 \
  --dry-run
```

Write JSON for later replay/training use:

```bash
python3 deploy/simulator/simulator.py \
  --scenario normal-journey \
  --seed 42 \
  --output-json /tmp/normal-journey.json
```

Replay generated JSON through the replay runner in dry-run mode:

```bash
python3 deploy/replay/replay_runner.py \
  /tmp/normal-journey.json \
  --dry-run \
  --no-wait \
  --replay-run-id sim-replay-local-1
```

The replay runner accepts simulator JSON arrays directly and wraps them as an in-memory replay
scenario. Generated events remain unchanged and do not receive replay-specific fields.

Golden simulator outputs used for no-Docker replay regression tests live under
`deploy/replay/regression/`. They currently cover normal journey, temperature excursion, and
telemetry loss with fixed seeds. Update those fixtures intentionally when simulator behavior changes.

Publish to a local MQTT broker:

```bash
python3 deploy/simulator/simulator.py \
  --scenario door-open-event \
  --seed 42 \
  --publish-mqtt \
  --mqtt-host localhost \
  --mqtt-port 1883
```

Use `--dry-run` with `--publish-mqtt` flags to print payloads without publishing.

## Options

- `--seed`: deterministic random seed.
- `--scenario`: one of the supported scenario names.
- `--event-count`: number of base generated events.
- `--output-json`: write a JSON array of telemetry events.
- `--publish-mqtt`: publish events with `mosquitto_pub`.
- `--dry-run`: print MQTT topic/payload lines without publishing.
- `--container-id`, `--device-id`, `--carrier-id`: override generated IDs.
- `--start-time`: ISO timestamp for the first event.
- `--interval-seconds`: base interval between events.
- `--topic-template`: MQTT topic template, default `reefer/{carrierId}/{containerId}/telemetry`.

## Tests

Run non-Docker tests:

```bash
python3 -m unittest discover -s deploy/simulator/tests
```

The tests cover deterministic generation, duplicate sequence numbers, telemetry-loss gaps, out-of-order timestamps, validation, and JSON output compatibility.

Replay regression tests also exercise simulator output through `deploy/replay/replay_runner.py`:

```bash
python3 -m unittest discover -s deploy/replay/tests
```

## Current Limitations

- MQTT publishing requires `mosquitto_pub` on the host.
- The simulator does not seed ontology/device data.
- There is no Docker-backed end-to-end simulator smoke test yet.
- Generated JSON is a telemetry event array; replay scenario wrapping is handled in memory by
  `deploy/replay/replay_runner.py` for dry-run and MQTT replay.
- Simulator JSON does not include `carrier_id`; replay uses the simulator default carrier ID when
  rendering the MQTT topic.

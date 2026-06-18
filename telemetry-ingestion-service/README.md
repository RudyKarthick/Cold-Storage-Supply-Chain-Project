# Telemetry Ingestion Service

Spring Boot service for the Cold Chain Optimizer telemetry boundary. It consumes raw reefer telemetry from Kafka, validates and canonicalizes readings, deduplicates `(device_id, sequence_number)`, writes validated readings to TimescaleDB and Valkey, and republishes validated or quarantined events.

## Implemented requirements

- `FR-ING-01`: accepts temperature, humidity, GPS, door, battery, device, container, sequence, and device timestamp fields.
- `FR-ING-04`: deduplicates readings with a Valkey-backed sliding window.
- `FR-ING-05`: includes a timestamp-based reordering service for buffered bursts.
- Sequence-gap detection: tracks last seen `sequence_number` per device/container and records a `telemetry.sequence.gap` metric when gaps are detected without quarantining otherwise-valid readings.
- GPS teleport detection: compares the current GPS point to the previous accepted point and quarantines physically impossible movement.
- Frozen sensor detection: quarantines readings when all sensor values remain unchanged beyond the configured frozen-value window.
- Raw message archive: stores every raw payload before validation and updates processing status to `VALIDATED` or `QUARANTINED`.
- Kafka output producers wait for broker acknowledgement with a bounded timeout before raw archive rows are marked successful.
- Deduplication keys are committed only after validated readings are durably persisted and published.
- `DR-SCHEMA-01`: validates required schema fields before downstream processing.
- `DR-UNITS-02`: canonicalizes Celsius/Fahrenheit readings to Celsius.
- `EC-SEN-03`: quarantines negative Kelvin and out-of-range humidity.
- `OBS-METRIC-01`: exposes actuator, Prometheus metrics, and common service tags.

## Local build

```bash
mvn clean verify
```

For integration tests, Docker must be available because the test profile uses Testcontainers for Kafka, Timescale/Postgres, and Valkey.

Run one unit test class:

```bash
mvn -Dtest=ValidationPipelineTest test
```

Run one integration test class without also running unit tests:

```bash
mvn -Dskip.unit.tests=true -Dit.test=IngestionPipelineIT verify
```

Run all integration tests without unit tests:

```bash
mvn -Dskip.unit.tests=true verify
```

Inspect the JaCoCo report after `mvn verify`:

```bash
open target/site/jacoco/index.html
```

If `open` is unavailable, load `target/site/jacoco/index.html` in a browser.

## Failure-mode coverage

The test suite now covers these production hardening cases:

- Kafka publish failure for validated and quarantine outputs propagates and does not mark raw archive rows as successfully processed.
- TimescaleDB validated-reading persistence failure prevents validated Kafka publication.
- Raw archive persistence failure stops processing before publish or downstream persistence.
- Valkey failure during deduplication or telemetry-state lookup fails closed; the message remains archived as `RECEIVED` and no validated/quarantine output is published.
- Duplicate storms publish and persist exactly one validated reading while routing the remaining inputs to duplicate quarantine and archiving each input.
- Replay/backfill bursts with out-of-order sequence numbers remain valid, are archived, persisted, and published without false quarantine; stale backfill does not move telemetry state backward.

## Manual Kafka smoke test

With Kafka, TimescaleDB, and Valkey configured through `application.yml` or environment variables, start the service and publish a raw JSON message:

```bash
kafka-console-producer --bootstrap-server localhost:9092 --topic reefer.telemetry.raw
```

Example payload:

```json
{
  "device_id": "manual-device-1",
  "container_id": "manual-container-1",
  "sequence_number": 1001,
  "device_timestamp": "2026-06-11T10:00:00Z",
  "temperature": 4.2,
  "temperature_unit": "CELSIUS",
  "relative_humidity": 82.5,
  "latitude": 25.7617,
  "longitude": -80.1918,
  "door_open": false,
  "battery_voltage": 3.75
}
```

Consume validated or quarantined output:

```bash
kafka-console-consumer --bootstrap-server localhost:9092 --topic reefer.telemetry.validated --from-beginning
kafka-console-consumer --bootstrap-server localhost:9092 --topic reefer.telemetry.quarantine --from-beginning
```

## Relevant configuration

```yaml
cco:
  ingestion:
    dedup-window-minutes: 10
    max-gps-speed-kph: 180.0
    frozen-sensor-window-seconds: 3600
    min-temperature-celsius: -50.0
    max-temperature-celsius: 60.0
    kafka-publish-timeout: 5s
```

## Runtime dependencies

- Kafka topic `reefer.telemetry.raw`
- Kafka topic `reefer.telemetry.validated`
- Kafka topic `reefer.telemetry.quarantine`
- PostgreSQL with TimescaleDB extension
- Valkey or Redis
- Apicurio Registry endpoint for Avro schema registry integration

## Current gaps

- Replay endpoint is accepted but not wired to a replay use case yet.
- Integration tests require Docker; without Docker they are skipped by Testcontainers.
- Sequence-gap events are currently emitted as Micrometer metrics and logs; they are not yet published to a dedicated Kafka topic.

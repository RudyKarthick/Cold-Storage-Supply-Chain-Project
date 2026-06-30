# feature-service

Kafka Streams feature engineering service for the Cold Chain Optimizer.

## What This Service Does

`feature-service` turns validated reefer telemetry into per-batch feature vectors for the
RUL prediction service. It is implemented as a Kafka Streams application with a state store,
not as a Spring `@KafkaListener` loop.

## Responsibility (Architecture section 6.5)

Consumes `reefer.telemetry.validated`, joins each reading with ontology-derived batch
tolerances, and produces `reefer.features` for RUL inference.

This service is a Kafka Streams topology, not a one-message-at-a-time `@KafkaListener`
consumer. Stateful aggregation belongs in Kafka Streams state stores; thermal-dose math
belongs in pure domain classes.

SRS requirements: FR-RUL-01, FR-RUL-04, FR-RUL-05, FR-ONT-04, FR-ONT-05, EC-BIZ-02,
EC-MOD-04, EC-MOD-05.

## Computed Features

`FeatureComputation` is pure domain code with no Kafka, Spring, or persistence imports.
For each batch it updates:

- Rolling temperature mean: `sum(temp) / reading_count`
- Rolling temperature variance: population variance, `E(temp^2) - mean^2`
- Excursion count: number of readings where `temperature > max safe temperature`
- Excursion magnitude: cumulative `temperature - max safe temperature` for excursions
- Degree-hours / thermal dose: excursion magnitude multiplied by elapsed hours since the previous in-order reading
- Humidity deviation: average absolute deviation from the MVP target humidity of `85%RH`
- Door-open count: number of readings where `doorOpen == true`
- Time-in-transit: elapsed time between first and latest device timestamps

Thermal dose is cumulative and monotonically non-decreasing within a batch transit. A later safe reading does not undo damage from an earlier excursion.

Out-of-order readings are counted in rolling statistics, but negative elapsed time is explicitly tracked as `outOfOrderReadings` and contributes `0` degree-hours so dose cannot decrease.

If a validated reading has no `batchId`, the current MVP behavior is to fall back to the
`containerId` as the aggregation key. That keeps the stream deterministic and avoids dropping
telemetry silently, but it is also surfaced as a limitation until the ontology join supplies
canonical batch identity for every reading.

## Kafka Streams

`FeatureTopology` consumes `reefer.telemetry.validated`, re-keys readings by `batchId`, stores running `FeatureAccumulator` state in a Kafka Streams state store, and emits `FeatureVector` JSON to `reefer.features`.

The safe temperature tolerance comes through `ToleranceLookupPort`, which is implemented by the ontology adapter boundary. Tests use `FakeToleranceLookup` so the topology remains deterministic without a broker.

## Testing

Test classes:

- `FeatureComputationTest`: proves pure feature math for mean, variance, excursions, degree-hours, humidity deviation, door events, transit time, missing batch fallback, same timestamps, reversed timestamps, and humidity extremes.
- `IrreversibilityTest`: proves cumulative thermal dose does not decrease after temperature returns to the safe range.
- `FeatureTopologyTest`: proves the Kafka Streams topology emits feature vectors, updates aggregation over multiple readings, handles missing `batchId`, and preserves logical output after out-of-order readings using `TopologyTestDriver`.
- `FeaturePipelineIT`: runs the same deterministic in-memory topology path as a lightweight integration test without requiring a broker.

```bash
# Unit + topology + lightweight integration tests
mvn clean verify

# Fast unit/topology tests only
mvn test
```

JaCoCo report:

```bash
open target/site/jacoco/index.html
```

## Current Limitations

- Ontology tolerance lookup is implemented through `OntologyToleranceAdapter` against
  `ontology-service`'s `/containers/graph-query` endpoint. Tests still use
  `FakeToleranceLookup` for deterministic topology coverage.
- Tests use `TopologyTestDriver`, not a production Kafka/Testcontainers pipeline.
- Schema Registry compatibility is not implemented or tested yet.
- Windowing is simplified to cumulative per-key state; production hopping/tumbling window policy is still pending.
- Humidity target is fixed at `85%RH` in the MVP computation and should move to commodity/ontology configuration later.
- `KafkaFeaturePublisher` is intentionally unused in V1 because the Kafka Streams
  topology emits `reefer.features` directly.

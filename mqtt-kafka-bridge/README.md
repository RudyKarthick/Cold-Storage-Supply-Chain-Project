# MQTT Kafka Bridge

The MQTT Kafka Bridge is the only component in the platform that speaks MQTT. It subscribes to `reefer/+/+/telemetry`, extracts carrier and container IDs from the topic, and republishes each payload byte-for-byte to Kafka topic `reefer.telemetry.raw`.

It deliberately does not validate, transform, parse, or canonicalize telemetry payloads. That remains the responsibility of `telemetry-ingestion-service`.

## Reliability Behavior

- Kafka publishing uses an idempotent producer with `enable.idempotence=true` and `acks=all`.
- MQTT disconnect handling reconnects with bounded exponential backoff for EC-NET-01.
- Valkey stores a per-device MQTT message ID dedup window to suppress QoS 1 redeliveries before Kafka publish.
- TODO NFR-MAINT-02: Replace with EMQX OSS when scaling beyond single-broker.

## Tests

- `TopicParserTest` proves MQTT topic routing extracts carrier/container IDs and rejects invalid topics.
- `BridgeServiceTest` proves unique MQTT messages publish once and duplicate message IDs are blocked.
- `BridgeIntegrationIT` exercises parser + bridge service + dedup + publisher behavior with in-memory adapters so it runs reliably without Docker.

## Run

```bash
mvn clean verify
```

From this module only:

```bash
cd mqtt-kafka-bridge
mvn clean verify
```

JaCoCo report:

```bash
open target/site/jacoco/index.html
```

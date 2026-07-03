# ontology-service

Time-bounded supply-chain entity graph for the Cold Chain Optimizer.

## Responsibility (Architecture §6.4)

Owns the relationships between Reefer Container → Sensor → Perishable Batch → Carrier.
Every relationship carries `valid_from` / `valid_to` so the graph can be reconstructed
**as-of any past timestamp** — even after mid-shipment reassignment or reefer reuse.
Stores per-batch thermal profiles and resolves mixed loads to the tightest tolerance.

The V2 metadata foundation also exposes read-only configuration-backed business-rule metadata for
facilities, warehouses, transport lanes, customers, customer priority, and SLA policies. These
lookups are not wired into risk evaluation, RUL, telemetry validation, or agent decisions yet.

SRS requirements: FR-ONT-01..06, EC-BIZ-03, EC-MOD-05, NFR-MAINT-01.

## Read-only APIs

Existing graph/profile APIs:

- `GET /containers/{containerId}/as-of/{asOf}`
- `POST /containers/graph-query`
- `GET /batches/{batchId}/thermal-profile`
- `GET /batches/containers/{containerId}/tightest-profile?asOf={instant}`

V2 metadata and business-rule lookup APIs:

- `GET /business-rules/facilities`
- `GET /business-rules/facilities/{facilityId}`
- `GET /business-rules/warehouses`
- `GET /business-rules/warehouses/{warehouseId}`
- `GET /business-rules/lanes`
- `GET /business-rules/lanes/{laneId}`
- `GET /business-rules/customers`
- `GET /business-rules/customers/{customerId}`
- `GET /business-rules/customers/{customerId}/priority`
- `GET /business-rules/customers/{customerId}/sla-policy`
- `GET /business-rules/sla-policies`
- `GET /business-rules/sla-policies/{policyId}`

V3 fixture-backed Digital Twin APIs:

- `GET /v3/digital-twin/shipments/{shipmentId}`
- `GET /v3/digital-twin/shipments/{shipmentId}/timeline`
- `GET /v3/digital-twin/lanes/{laneId}`
- `GET /v3/digital-twin/replay-snapshots/{replaySnapshotId}`

The Digital Twin APIs are read-only and fixture-backed. They load validated classpath copies of
`docs/fixtures/v3/digital-twin/`, return `fixtureBacked=true`, `productionData=false`, and do not
change decision, risk, RUL, telemetry, agent, replay, or analytics behavior. Missing IDs return
clean `404` responses; fixture loading failures return clean unavailable responses.

Configuration-backed metadata lives in:

- `src/main/resources/facilities.yml`
- `src/main/resources/lanes.yml`
- `src/main/resources/customers.yml`
- `src/main/resources/sla-policies.yml`

The service validates cross-references at startup, for example lane facility references and customer
SLA policy references. This slice is a metadata expansion only; runtime decision behavior is
unchanged.

## Running locally

```bash
# 1. Start infra (Postgres only — no Kafka/Redis for this service)
docker compose up -d postgres

# 2. Run from IDE pointed at application-local.yml
# or:
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## Testing

```bash
# Fast unit tests (no infra)
mvn test

# Integration tests (Testcontainers spins Postgres automatically)
mvn verify
```

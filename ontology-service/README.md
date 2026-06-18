# ontology-service

Time-bounded supply-chain entity graph for the Cold Chain Optimizer.

## Responsibility (Architecture §6.4)

Owns the relationships between Reefer Container → Sensor → Perishable Batch → Carrier.
Every relationship carries `valid_from` / `valid_to` so the graph can be reconstructed
**as-of any past timestamp** — even after mid-shipment reassignment or reefer reuse.
Stores per-batch thermal profiles and resolves mixed loads to the tightest tolerance.

SRS requirements: FR-ONT-01..06, EC-BIZ-03, EC-MOD-05, NFR-MAINT-01.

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

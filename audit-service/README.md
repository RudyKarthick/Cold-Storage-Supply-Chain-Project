# audit-service

Tamper-evident compliance ledger for Cold Chain Optimizer decision lineage.

The service consumes terminal decision/action/risk/notification streams and appends each source event once into a hash-chained Postgres ledger. Each record stores the canonical JSON payload, sequence number, previous hash, and current SHA-256 hash.

## Consumed Topics

- `agent.decisions.log`
- `tms.actions.executed`
- `reefer.risk.state`
- `notifications.outbound`

## APIs

- `GET /audit/lineage?containerId=<id>&from=<instant>&to=<instant>`
- `GET /audit/verify`

## Integrity Model

- Canonical JSON uses sorted keys and no incidental whitespace.
- Hash input is `previousHash + canonicalPayload + sequenceNumber + timestamp`.
- Genesis hash defaults to 64 zeros.
- Duplicate source event IDs are ignored so Kafka redelivery does not fork the chain.
- Rows are append-only by design; production DB grants should not include update/delete.

## Tests

- `HashChainTest` proves deterministic canonical hashing and genesis linkage.
- `VerificationServiceTest` proves intact chains verify and tampering/reordering is detected.
- `AuditChainIT` uses Testcontainers Kafka and Postgres to prove end-to-end ingest, idempotency, lineage query, and DB tamper detection.

Run:

```bash
mvn -pl audit-service -am clean verify
```

Inspect coverage:

```bash
open audit-service/target/site/jacoco/index.html
```

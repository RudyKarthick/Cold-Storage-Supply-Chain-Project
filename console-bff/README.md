# console-bff

Backend-for-Frontend for the Cold Chain Optimizer dispatch console.

The BFF owns no domain rules. It projects live risk and device-alert streams into a fast fleet read model, calls upstream services for container detail on demand, and forwards operator commands to notification-service and agent-service.

## Main Endpoints

- `GET /api/bff/fleet`
- `GET /api/bff/containers/{containerId}`
- `GET /api/bff/alerts/open`
- `POST /api/bff/alerts/{alertId}/ack`
- `POST /api/bff/alerts/{alertId}/snooze`
- `GET /api/bff/agent/status`
- `GET /api/bff/agent/decisions`
- `GET /api/bff/analytics/summary`
- `POST /api/bff/copilot/ask`
- `POST /api/bff/agent/kill-switch`
- `POST /api/bff/agent/approvals/{decisionId}/approve`
- `POST /api/bff/agent/approvals/{decisionId}/reject`

`GET /api/bff/agent/decisions` forwards query parameters to `agent-service` and returns the
read-only paginated decision ledger response. Supported filters are `containerId`, `outcome` or
`status`, `source`, `from`, `to`, `page`, and `size`.

`GET /api/bff/analytics/summary` is a read-only V2 foundation endpoint. It aggregates available
agent decision ledger data into total decisions, decisions by outcome, decisions by source, and
human-approval-required count. It also includes RUL `/model/health` when available; if RUL health is
unavailable, that field is `null`. The decision breakdown currently uses the first decision page
requested from `agent-service`, so it is an operational summary rather than a complete analytics
warehouse.

The analytics response also contains `ontologyEnrichment`, a best-effort read-only section backed by
`ontology-service` `/business-rules/...` lookups. It only enriches decision records that already
contain explicit linkage fields such as `customerId`, `slaPolicyId`, `laneId` or `transportLaneId`,
`facilityId`, or `warehouseId`. If those fields are absent, the enrichment maps remain empty and the
status is `REQUIRES_DECISION_TO_ONTOLOGY_LINKAGE`. If ontology is unavailable, existing analytics
still return and the enrichment status is `NOT_AVAILABLE` or `PARTIAL_AVAILABLE_DATA`.

`POST /api/bff/copilot/ask` is a read-only V2 proxy to `knowledge-service` `POST /ask`.
The BFF does not generate, rewrite, or substitute copilot answers. It forwards only the
knowledge-service-supported `query` and `topK` fields, returns the upstream JSON response, and lets
upstream errors surface to the console so the UI can show an unavailable state. The expected MVP/V2
request body follows the existing knowledge contract:

```json
{
  "query": "What should I do for a temperature excursion?",
  "topK": 5
}
```

The BFF also accepts optional context identifiers: `containerId`, `customerId`, `laneId`,
`transportLaneId`, `facilityId`, `warehouseId`, and `slaPolicyId`. It performs best-effort read-only
ontology/business-rule lookups for those IDs and returns a `contextEnrichment` status in the BFF
response. The current `knowledge-service` `/ask` API does not support structured contextual input,
so looked-up metadata is not forwarded to the LLM request yet. Normal copilot behavior is preserved
when context IDs are omitted or ontology is unavailable.

Run:

```bash
mvn -pl console-bff -am clean verify
```

## Console-Facing Contract Tests

Lightweight no-Docker contract fixtures live under:

```text
console-bff/src/test/resources/contracts/
```

They cover the read-only console-facing endpoints:

- `GET /api/bff/agent/decisions`
- `GET /api/bff/analytics/summary`
- `POST /api/bff/copilot/ask`

The tests verify required top-level fields, nullable fields, list/map fields, documented fallback
behavior for unavailable upstream services, and that the BFF does not invent decision rows or
copilot answers. They intentionally allow additive fields so compatible endpoint evolution does not
break the contract suite.

Run:

```bash
mvn -pl console-bff -am test
```

These tests are also included in the repository fast lane because `./scripts/test-fast.sh` runs
`mvn test`.

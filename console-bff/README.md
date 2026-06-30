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
- `POST /api/bff/agent/kill-switch`
- `POST /api/bff/agent/approvals/{decisionId}/approve`
- `POST /api/bff/agent/approvals/{decisionId}/reject`

`GET /api/bff/agent/decisions` forwards query parameters to `agent-service` and returns the
read-only paginated decision ledger response. Supported filters are `containerId`, `outcome` or
`status`, `source`, `from`, `to`, `page`, and `size`.

Run:

```bash
mvn -pl console-bff -am clean verify
```

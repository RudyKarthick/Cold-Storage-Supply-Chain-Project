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
- `POST /api/bff/agent/kill-switch`
- `POST /api/bff/agent/approvals/{decisionId}/approve`
- `POST /api/bff/agent/approvals/{decisionId}/reject`

Run:

```bash
mvn -pl console-bff -am clean verify
```

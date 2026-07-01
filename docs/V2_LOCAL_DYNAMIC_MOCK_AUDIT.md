# V2 Local Dynamic Mock Audit

This audit covers no-Docker localhost behavior for the React console. It separates frontend mock simulation from real backend integration. The dynamic mock mode is for local UI testing only and must not be described as production streaming, persistence, security, Kafka/MQTT processing, or real RUL/risk execution.

## Summary

The repository already has dev-only mock auth and mock API modes. The current feasible path is a frontend-only live mock simulation enabled by:

```bash
VITE_AUTH_MODE=mock VITE_API_MODE=mock VITE_MOCK_LIVE=true npm run dev
```

This is feasible on a personal laptop without Docker because it mutates local browser/mock module state and refreshes React Query data. Docker/full-stack services are still required for production-like event processing, persistence, auth, Kafka/MQTT, and service-to-service verification.

## Audit Items

| Item | Already implemented | Not implemented | Feasible without Docker | Requires Docker/full stack | Recommended approach |
| --- | --- | --- | --- | --- | --- |
| live telemetry movement on Fleet Map | Mock fleet records exist and live mock mode can move GPS positions locally. | Real telemetry ingestion and map updates from backend event streams are not part of mock mode. | Yes, as frontend mock state. | Yes, for real MQTT/Kafka/backend telemetry. | Use deterministic local mock ticks for browser testing; validate real telemetry separately through Docker smoke. |
| Safe -> Warning -> Critical mock risk progression | Live mock mode can escalate one mock container over ticks. | It does not run the real risk-service hysteresis/debounce logic. | Yes, as a local scripted progression. | Yes, for real risk-service behavior. | Keep simple deterministic frontend progression and label it mock-only. |
| dynamic temperature/humidity changes | Live mock mode can add/update optional frontend telemetry values. | The real fleet API schema does not currently require temperature/humidity in fleet summaries. | Yes, using optional frontend-only fields rendered only when present. | Yes, for service-derived telemetry history. | Keep fields optional and mock-only; do not change backend schemas. |
| dynamic alert creation/update | Live mock mode can create/update a local critical alert. Acknowledge/snooze already mutate local mock alert state. Approval-triggered recovery can resolve the associated local mock alert and remove it from open-alert results. | No backend notification persistence is simulated. | Yes, as local mock alert state. | Yes, for real notification-service lifecycle/persistence. | Upsert a deterministic mock alert on critical transition and resolve it after local recovery completes. |
| dynamic agent decision creation/update | Live mock mode can append a local decision row when critical is reached. Approval can append an `APPROVED_EXECUTED` mock decision and start recovery. | It does not execute agent-service guardrails, HITL gates, action publishing, TMS integration, or decision ledger persistence. | Yes, as local mock decision state. | Yes, for real agent decision generation and ledger persistence. | Append a local mock decision; if kill switch is enabled, record blocked/halted status instead of a proposed action. On approval, append a mock execution/recovery decision. |
| mock local state for acknowledge/snooze/approve/reject/kill switch | Implemented in mock API mode through local frontend state. | No real backend write behavior is tested. | Yes. | Yes, for real write-path validation. | Keep existing mock mutations and continue documenting that they are not backend proof. |
| real event pipeline simulation | Replay and simulator dry-runs exist, but browser mock mode does not publish events. | Real MQTT -> Kafka -> services pipeline is not simulated in the browser. | Partially feasible as dry-run scripts only, not as real pipeline. | Yes. | Do not fake the pipeline in the frontend. Use replay/simulator dry-runs for no-Docker checks and Docker smoke for real pipeline. |
| backend persistence simulation | Local frontend arrays preserve state while the page session/module remains active. | No durable database, decision ledger, alert table, or audit persistence is simulated. | Only as transient browser/module state. | Yes. | Do not fake persistence. Label local state as transient mock data. |
| RUL/risk calculation simulation | Mock live mode uses scripted risk progression. | It does not invoke real RUL calculation, model loading, deterministic fallback, or risk-service rules. | Yes, as scripted UI state only. | Yes, for real RUL/risk logic. | Keep scripted progression for UX testing; rely on service tests and Docker verification for real calculations. |
| Copilot/RAG mock behavior | Mock copilot response exists. | It does not call knowledge-service or real retrieval in mock API mode. | Yes, as static/local response. | Yes, for real RAG and knowledge-service behavior. | Keep mock response; optionally mention live mock context if active; never claim real RAG was used. |
| auth/security limitation | Mock auth exists and is visibly labeled. Real OIDC remains default. | Mock auth is not production security. | Yes, for local UI access only. | Yes, for real Keycloak/OIDC validation. | Keep mock auth opt-in and visibly labeled; do not weaken backend auth. |
| latency/performance visibility | No-Docker benchmark report exists for local workflow timing. | No production latency/throughput or Docker performance is proven. | Yes, for approximate local workflow timing. | Yes, for production-like service performance. | Keep benchmark report local-only; use Docker/full stack for service performance evidence. |

## Recommendation

Implement and keep only the frontend-local dynamic behavior for no-Docker browser testing:

- opt-in `VITE_MOCK_LIVE=true`
- deterministic local tick advancement
- GPS drift, telemetry values, timestamps, and risk progression
- local alert/decision/analytics updates
- kill-switch blocked/halted decision behavior
- approval-triggered local corrective-action recovery from critical to safe
- local alert resolution after recovery
- visible `Mock Auth`, `Mock API`, and `Live Mock Simulation` indicators

Do not fake:

- production auth/security
- backend persistence
- real Kafka/MQTT pipeline
- real RUL/risk calculations
- real RAG retrieval
- Docker/Testcontainers verification

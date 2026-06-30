# Known Limitations: v1.0-mvp

This file is part of the release boundary. Do not remove limitations by implying unverified behavior is complete.

## Critical Before Production, Not Critical For V1 MVP

- No real customer telemetry integration has been verified.
- No full Docker-backed verification was completed in the June 30, 2026 audit because Docker/Testcontainers was unavailable.
- No load test proves the SRS latency or throughput targets.
- No production cloud/k3s deployment was verified.
- No production security review, penetration test, SBOM gate, or signed-image process was verified.

## MVP Technical Limitations

- RUL serving uses deterministic fallback behavior unless a real MLflow/ONNX model is configured.
- The training script logs a placeholder MLflow run and does not train/export a real commodity-specific model.
- Schema-registry compatibility is not comprehensively tested.
- Payloads are JSON DTOs in the MVP event path.
- Sequence-gap events are metrics/logs, not a dedicated Kafka topic.
- Feature windowing is cumulative per key; production hopping/tumbling policy is deferred.
- Humidity target is fixed at `85%RH` in feature computation.
- The console fleet map uses placeholder coordinates when BFF fleet data lacks real coordinates.
- Fleet-wide agent decision-log browsing is not implemented in the console/BFF.
- Local Ollama/RAG behavior depends on installed models and machine resources.

## Security And Compliance Limitations

- Device certificate persistence, rotation, revocation, and broker ACL management are incomplete.
- Device lifecycle events are boundary placeholders, not a full lifecycle-management workflow.
- Console RBAC depth is MVP-level.
- Hash-chained audit is implemented, but long-term WORM/object-lock retention is not production-verified.
- FDA/DSCSA/FSMA/GDP compliance support is architectural and audit-oriented; formal validation is not complete.

## Explicitly Deferred To V2+

- Real carrier/customer telemetry integration.
- Real TMS/WMS/customs/labor feasibility integrations.
- Carrier SMS or driver-app push.
- Corridor-level optimization.
- Multi-tenant SaaS mode.
- Production outbox pattern.
- Model drift monitoring and scheduled retraining.
- Replay-mode UI.
- Production SRE dashboards and alert rules.

## Presentation Caveat

The presentation should use the wording in [PRESENTATION_VALIDATION.md](PRESENTATION_VALIDATION.md). Claims like "16 microservices" and "100% integration-tested" are not supported by this repository as-is.

# V3 Phase 3K Prediction BFF Proxy and Console UI

Phase 3K exposes the disabled-by-default V3 prediction inference endpoint through `console-bff` and adds a read-only React console demo page.

This phase does not integrate predictions into risk, agent, decision, telemetry, or guardrail behavior. It does not make predictions active by default, add a database, or modify Docker.

## BFF Endpoint

```http
POST /api/bff/v3/predictions/infer
```

The BFF forwards the request body to:

```http
POST /v3/predictions/infer
```

in `rul-service`.

Successful responses are passed through as JSON so the console receives:

- prediction target scores,
- confidence,
- deterministic explanations,
- top signals,
- limitations,
- `fixtureBacked`,
- `productionData=false`,
- `runtimeServing`,
- synthetic/reference warning text.

If `rul-service` returns a disabled/inactive response, the BFF preserves that inactive response. If `rul-service` is unavailable, the BFF returns a clean `503` response with non-production metadata and no stack trace.

## Console Page

The React console adds:

```text
V3 Predictions
```

The page includes an editable JSON payload textarea and a `Run prediction` action. It displays:

- fixture/non-production metadata,
- prediction scores,
- confidence,
- deterministic explanation summary,
- top signals,
- confidence reason,
- business interpretation,
- limitations,
- recommended operator review.

The page also supports `VITE_API_MODE=mock` with representative synthetic prediction data for no-Docker UI testing.

## Safety Boundary

Phase 3K is a visibility/demo slice only.

It does not:

- change `/predict`,
- alter deterministic RUL behavior,
- change risk transitions,
- change agent decisions,
- alter guardrails,
- persist prediction results,
- trigger alerts,
- create recommendations,
- claim production ML.

The prediction page is explicitly labeled synthetic baseline/reference only.

## Validation

Validated by:

- BFF proxy tests for success, disabled response, invalid payload propagation, and unavailable RUL service.
- Frontend component tests for prediction rendering, visible warnings, explanations, and invalid payload states.
- TypeScript build.
- Vite production build.
- No-Docker fast validation workflow.

Commands:

```bash
mvn -pl console-bff -am test

cd web/console
npm run test:run
npm run build

cd ../..
./scripts/test-fast.sh
```

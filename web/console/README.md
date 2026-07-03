# Cold Chain Dispatch Console

React + TypeScript + Vite operator console for the Cold Chain Optimizer platform.

This milestone implements the V1 MVP operator console surfaces that are backed by
the current API Gateway and `console-bff` contracts.

## What It Does

- Authenticates the operator with Keycloak using the public `cco-console` SPA client.
- Calls the API Gateway, not `console-bff` directly.
- Polls `GET /api/bff/fleet` every few seconds.
- Renders containers on a MapLibre map.
- Colors containers by BFF risk state:
  - `SAFE`: green
  - `WARNING`: amber
  - `CRITICAL`: red
  - `telemetryLost=true`: grey/hollow
- Opens a read-only detail panel from `GET /api/bff/containers/{containerId}`.
- Lists open alerts from `GET /api/bff/alerts/open`.
- Shows the read-only fleet-wide agent decision log from `GET /api/bff/agent/decisions`.
- Shows a read-only analytics page from `GET /api/bff/analytics/summary`.
- Shows optional fixture-backed V3 domain analytics context when the analytics summary already
  includes explicit `shipmentId`, `customerId`, `incidentId`, or `replayRunId` linkage.
- Shows a read-only Copilot page backed by `POST /api/bff/copilot/ask`.
- Shows optional fixture-backed V3 domain context on the Copilot page when operators provide
  explicit shipment, customer, incident, or replay IDs.
- Shows a read-only V3 Domain Context page backed by fixture-labeled BFF proxy endpoints under
  `/api/bff/v3/domain/...`.
- Shows a read-only V3 Predictions page backed by `POST /api/bff/v3/predictions/infer`.
- Shows a read-only V3 Recommendations page backed by
  `POST /api/bff/v3/decision-intelligence/recommendations`.
- Shows a read-only V3 Digital Twin page backed by BFF proxy endpoints under
  `/api/bff/v3/digital-twin/...`.
- Provides an expandable decision explanation panel using existing ledger fields: reason, source,
  outcome, confidence, proposed action, human-approval flag, and guardrail details.
- Shows optional fixture-backed `Business Context` inside expanded decision details only when the
  decision record already contains explicit linkage IDs such as `shipmentId`, `customerId`,
  `incidentId`, or `replayRunId`.
- Allows alert acknowledge and snooze actions through the BFF.
- Shows pending human approvals from the agent status endpoint and allows approve/reject.
- Shows and toggles the operator kill switch with explicit browser confirmation.

`FleetView`, `ContainerDetailView`, `AlertView`, `AgentStatusView`, and `AgentDecisionPage` TypeScript types mirror
the current `console-bff` Java DTOs. No additional API fields are assumed.

## Current Limitations

`GET /api/bff/fleet` currently returns risk and alert state but no latitude/longitude. The map
uses deterministic placeholder coordinates derived from `containerId` so the live map is usable
now. Replace this when `console-bff` exposes real container positions.

The decision log page is read-only and shows only existing ledger fields. It does not yet join
decision rows to audit lineage, original RUL predictions, or telemetry replay records.

When decision records include explicit V3 domain linkage fields, the expanded `Why` panel can show
fixture-backed shipment, customer, incident, or replay context. If no supported linkage exists, the
panel says `No domain linkage available for this decision yet.` The console does not infer linkage
from unrelated fields and does not present fixture data as production data.

The explanation panel is intentionally a simple JSON/detail view. It explains the recorded agent
decision context and guardrail result available in the ledger; it does not yet render full upstream
RUL/risk lineage.

The analytics page is a V2 foundation view. It shows agent decision KPIs and best-effort RUL model
health when the BFF can reach `rul-service`; it does not yet provide long-range trends, replay
comparisons, or a dedicated analytics read model.

The analytics page also renders best-effort ontology enrichment sections for customer priority, SLA
policy, transport lane, facility, and warehouse. These panels are explicitly labeled as available
data, not available yet, or requiring future decision-to-ontology linkage. Current decision records
usually do not include the required linkage fields, so empty ontology sections are expected until the
decision ledger records customer/lane/facility metadata.

The Analytics page can also show fixture-backed V3 domain context when the analytics summary includes
explicit `v3DomainContextLinkage` IDs. This section is labeled as fixture-backed reference context
only and can show customer impact, shipment/SLA context, incident timeline, and replay-linked
incident summaries. If no supported linkage exists, it says
`No V3 domain linkage available for analytics yet.` The console does not infer analytics linkage
from aggregate counts or labels.

The Copilot page is a V2 foundation view. It sends operator questions to the BFF, which proxies the
existing `knowledge-service` copilot endpoint. The console displays upstream answers, citations, and
insufficient-context/error states; it does not generate local answers or add new LLM behavior.
If knowledge-service returns an answer without citations/sources, the console labels it as
`Ungrounded` and shows an explicit warning that the answer is unverified and should not be presented
as grounded RAG evidence.
Operators can optionally enter container, customer, lane, facility, warehouse, and SLA policy IDs.
The BFF assembles read-only operational context and the page displays an `Operational Context` panel
with detected intent, coverage score, grounding readiness, missing context, fixture/non-production
metadata, and per-section context status. The current knowledge-service API is still called only with
`query` and `topK`; operational context is response metadata only and is not used to generate or
ground the answer.
The page also displays an `Operational Brief` panel when the BFF returns one. The brief is a
deterministic, template-based summary of situation, risk/prediction, advisory, Digital Twin,
replay/incident, missing-context, evidence, and limitation sections. It is not an LLM answer and
does not change the grounded/ungrounded answer status.
Operators can also enter V3 `shipmentId`, `customerId`, `incidentId`, and `replayRunId` values to
retrieve fixture-backed domain context through the existing BFF V3 domain APIs. The UI displays this
as `Retrieved Domain Context` beside the answer and preserves the fixture metadata warning. This
retrieved context does not make an uncited answer grounded; citations/sources returned by
knowledge-service remain the grounding boundary.

The V3 Context page is a read-only fixture-backed reference view. It loads shipment context, customer
impact, incident timeline, and replay-linked incident context through the BFF and prominently displays
`fixtureBacked`, `productionData`, `source`, and `warning` metadata returned by the V3 domain APIs.
It does not display production customer data, does not prove real Miami-Dade integrations, and does
not change operational decision behavior.

The V3 Predictions page is a read-only synthetic/reference demo view. It accepts an editable feature
payload and calls the BFF V3 prediction proxy. It displays prediction target scores, confidence,
deterministic rule-based explanations, top signals, limitations, and fixture/non-production metadata.
It is not production ML, not SHAP attribution, not decision automation, and does not change risk or
agent behavior.

The V3 Recommendations page is a read-only advisory demo view. It accepts an editable decision
context payload and calls the BFF V3 decision-intelligence proxy. It displays ranked advisory
recommendations, score, confidence, policy factors, HITL indicators, guardrail blocks, qualitative
cost/impact estimates, explanations, and limitations. It does not execute actions, mutate decisions,
call LLMs, or change live agent behavior.

The V3 Digital Twin page is a read-only fixture-backed reference view. It loads shipment twin,
shipment timeline, lane, and replay snapshot context through the BFF V3 Digital Twin proxy APIs. It
displays shipment state, container state, facility/lane context, predicted state, advisory overlays,
timeline markers, replay snapshot context, and the returned `fixtureBacked`, `productionData`,
`source`, and `warning` metadata. It does not represent production Digital Twin data, does not mutate
state, and does not change decision, risk, RUL, telemetry, or agent behavior.

The Decision Center can also display a read-only comparison when a decision record carries advisory
recommendation metadata: current decision, advisory recommendation, differences, confidence, policy
factors, and explanation. The Analytics page can show advisory-only recommendation metrics when
available. These panels are visibility-only and do not prove backend execution, persistence, or
production recommendation quality.

The console uses polling for V1. SSE/WebSocket live updates are deferred.

## Environment

Create `.env.local` from `.env.example` if you need to override local defaults:

```bash
cp .env.example .env.local
```

Defaults match the local docker-compose stack:

```bash
VITE_API_BASE_URL=http://localhost:8080
VITE_KEYCLOAK_URL=http://localhost:8081
VITE_KEYCLOAK_REALM=cco
VITE_KEYCLOAK_CLIENT_ID=cco-console
VITE_FLEET_POLL_INTERVAL_MS=5000
```

For no-Docker frontend browser testing only, you can opt into mock auth and mock API data:

```bash
VITE_AUTH_MODE=mock VITE_API_MODE=mock npm run dev
```

For a dynamic local-only simulation, add:

```bash
VITE_AUTH_MODE=mock VITE_API_MODE=mock VITE_MOCK_LIVE=true npm run dev
```

Mock auth is not the default. When `VITE_AUTH_MODE=mock`, the console skips Keycloak redirect,
treats the browser user as `Mock Local Operator`, displays a visible `Mock Auth / Local Dev`
indicator, and keeps BFF/API calls on their normal paths with a local mock bearer token. Backend
services are still required for real data unless the page/test mocks API calls. Leave
`VITE_AUTH_MODE` unset for normal Keycloak/OIDC behavior.

Mock API is also not the default. When `VITE_API_MODE=mock`, the console does not call real
`/api/bff/...` endpoints. It displays representative local data for fleet, alerts, agent decisions,
agent status/kill switch, analytics, and copilot, and shows a visible `Mock API / Local Dev`
indicator. Mock alert acknowledge/snooze, approval approve/reject, and kill-switch actions update
local browser mock state so the UI visibly changes during no-Docker testing. These mock interactions
do not prove backend write behavior. Leave `VITE_API_MODE` unset for real BFF calls.

Live mock simulation is also not the default. When `VITE_API_MODE=mock` and `VITE_MOCK_LIVE=true`,
the console shows a visible `Live Mock Simulation` badge and periodically advances local mock state:
GPS positions drift slightly, temperature/humidity values change, one container escalates
`SAFE -> WARNING -> CRITICAL`, and the local mock alert, decision log, and analytics counts update
when critical risk is reached. This is deterministic local frontend state for no-Docker browser
testing only. If the mock kill switch is enabled before critical risk is reached, live simulation
records a blocked/halted mock decision instead of a proposed local action. Mock copilot responses may
mention active live mock context, but they do not use real RAG retrieval.

Live mock mode also supports a frontend-only closed loop: approving a pending mock `WARN_OPERATOR`
approval records an `APPROVED_EXECUTED` mock decision, starts local corrective-action recovery,
gradually cools and normalizes the container over later ticks, transitions risk
`CRITICAL -> WARNING -> SAFE`, and resolves the associated local mock alert. This is not real
backend execution, persistence, or streaming.

The local operator user from `deploy/bootstrap/keycloak-realm.json` is:

```text
username: operator
password: operator
```

If your Keycloak container was created before the `cco-console` client was added, recreate
Keycloak so the realm import picks up the new browser client:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d --force-recreate keycloak
```

For a fully clean local auth reset:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml down
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d keycloak api-gateway console-bff
```

## Run Locally

From `web/console`:

```bash
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

Log in through Keycloak. The app calls:

```text
http://localhost:8080/api/bff/fleet
http://localhost:8080/api/bff/containers/{containerId}
http://localhost:8080/api/bff/alerts/open
http://localhost:8080/api/bff/agent/status
http://localhost:8080/api/bff/agent/decisions
http://localhost:8080/api/bff/analytics/summary
http://localhost:8080/api/bff/copilot/ask
http://localhost:8080/api/bff/v3/domain/shipments/{shipmentId}/context
http://localhost:8080/api/bff/v3/domain/customers/{customerId}/impact
http://localhost:8080/api/bff/v3/domain/incidents/{incidentId}/timeline
http://localhost:8080/api/bff/v3/domain/replay-runs/{replayRunId}/incident-context
http://localhost:8080/api/bff/v3/predictions/infer
```

For frontend-only layout testing without Keycloak or backend services:

```bash
VITE_AUTH_MODE=mock VITE_API_MODE=mock npm run dev
```

Open `http://localhost:5173`. Pages render with local mock auth and representative mock data.
Use only `VITE_AUTH_MODE=mock` if you want to skip Keycloak while still testing real BFF calls.
Add `VITE_MOCK_LIVE=true` when you want the mock data to change while the browser is open.

## Build

```bash
npm run build
```

Expected result:

```text
vite build
✓ built
```

## Component Tests

The console has a lightweight Vitest + React Testing Library suite for read-only operator pages.
The tests mock `src/api/client.ts`, so they do not require backend services or Docker:

```bash
npm run test:run
```

Current coverage checks:

- Analytics summary cards and ontology enrichment status labels.
- Analytics V3 domain enrichment when explicit mock linkage exists, no-linkage state, fixture
  warning display, and clean missing/unavailable context states.
- Copilot question input, optional context fields, context enrichment status, and V3 Operational
  Context panel metadata.
- Copilot ungrounded-answer warning when the upstream response has no citations/sources.
- Agent Decision Center empty state, table rendering, and expandable `Why` detail panel.
- Agent Decision Center fixture-backed business-context enrichment, no-linkage state, V3 metadata
  warning display, and clean missing/unavailable context states.
- V3 Domain Context page rendering, successful fixture-backed context lookups, metadata warning
  display, missing ID handling, and unavailable-service handling.
- V3 Predictions page rendering, synthetic/non-production warning display, deterministic explanation
  display, mock prediction data, and invalid payload error states.
- Mock auth mode and unchanged default Keycloak auth path.
- Mock API mode, unchanged default real BFF fetch path, and representative mock page rendering.
- Mock API local interactions for alert acknowledge/snooze, approval approve/reject, and kill-switch
  toggle behavior.
- Live mock simulation deterministic state advancement, fleet status changes, generated critical
  alert, appended decision-log row, kill-switch blocked decision behavior, analytics count update,
  mock copilot context note, mock operational brief display, approval-triggered recovery, alert
  resolution, and static mock-mode preservation.

## Docker Stack Check

Start the backend stack first:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d
```

To produce a visible critical container:

```bash
ENV_FILE=deploy/.env.example deploy/smoke/smoke-test.sh
```

The fleet map should refresh automatically and show the smoke container as `CRITICAL` within a few seconds.

## Verification Notes

The local console verification path is component tests plus the TypeScript/Vite production build:

```bash
npm run test:run
npm run build
```

If Homebrew `node` is broken locally, run the same build with a working NVM Node binary:

```bash
/Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/typescript/bin/tsc -b
/Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/vite/bin/vite.js build
```

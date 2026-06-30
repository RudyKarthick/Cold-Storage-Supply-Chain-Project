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
```

## Build

```bash
npm run build
```

Expected result:

```text
vite build
✓ built
```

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

The TypeScript/Vite production build is the primary local console verification:

```bash
npm run build
```

If Homebrew `node` is broken locally, run the same build with a working NVM Node binary:

```bash
/Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/typescript/bin/tsc -b
/Users/rudykarthick/.nvm/versions/node/v20.19.5/bin/node ./node_modules/vite/bin/vite.js build
```

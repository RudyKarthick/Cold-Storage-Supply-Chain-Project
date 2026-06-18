# API Gateway

The API Gateway is the single external HTTP entry point for Cold Chain Optimizer. It owns edge concerns only: OIDC token validation, config-driven routing, per-actor rate limiting, CORS, and correlation ID propagation.

It contains no business logic. Downstream behavior remains in `console-bff`, `ontology-service`, and `device-registry-service`.

## Routes

Routes are configured in `application.yml`:

- `/api/bff/**` -> `console-bff`
- `/api/ontology/**` -> `ontology-service`
- `/api/devices/**` -> `device-registry-service`

## Security

- `/actuator/health` is the only unauthenticated path.
- All API routes require a valid Bearer token from Keycloak JWKS.
- Rate limiting keys use the authenticated subject claim.
- `X-Correlation-ID` is preserved when present or generated when absent.
- CORS allowed origins are configurable through `cco.gateway.cors.allowed-origins`.

## Run

```bash
mvn clean verify
```

From the repository root:

```bash
mvn -pl api-gateway clean verify
```

JaCoCo report:

```bash
open target/site/jacoco/index.html
```

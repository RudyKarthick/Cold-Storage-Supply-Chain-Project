# V2 Docker Verification Plan

This plan is for full-stack Docker/Testcontainers verification after no-Docker validation passes. Docker verification has **NOT YET RUN** until the commands below are executed and results are recorded.

## Prerequisites

- Docker Desktop or an equivalent Docker engine is installed and running.
- Docker Compose v2 is available through `docker compose`.
- Java 21 is active for Maven/Testcontainers checks.
- Maven can resolve project dependencies.
- Ports used by the compose stack are available locally.
- `deploy/.env.example` exists and is suitable for local verification.
- Enough CPU and memory are available for the local stack.
- Host port `5001` is available for the MLflow browser UI. The Docker-internal MLflow URL remains
  `http://mlflow:5000`.

## Disk-Space Warning

Docker image builds, Kafka/Postgres volumes, Maven artifacts, and Testcontainers images can consume several GB of disk space. Before starting, confirm available disk space:

```bash
df -h
docker system df
```

If disk space is tight, clean old Docker resources before running the plan.

## Command Sequence

Run from the repository root.

### 1. Confirm Docker Availability

```bash
docker version
docker compose version
```

Expected result:

- Docker client and server are reachable.
- Compose version prints successfully.

### 2. Build Docker Images

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml build
```

Expected result:

- All configured service images build successfully.
- No service image is left in a failed or partial state.

### 3. Start The Stack

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d
```

Expected result:

- Containers start without immediate restart loops.
- Infrastructure services become healthy or ready according to their compose configuration.
- MLflow UI is reachable from the host at `http://localhost:5001`.
- Services inside Docker still use `http://mlflow:5000`.

Check status:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml ps
```

### 4. Run Maven Verify

```bash
mvn verify
```

Expected result:

- Unit tests pass.
- Testcontainers-backed integration tests pass where configured.
- Build ends with `BUILD SUCCESS`.

### 5. Run Full-Stack Smoke Test

If the smoke script is applicable to the current stack state, run:

```bash
ENV_FILE=deploy/.env.example deploy/smoke/smoke-test.sh
```

Expected result:

- The smoke telemetry path completes.
- Expected downstream evidence appears for telemetry, RUL, risk, agent, alert, and audit paths where supported by the smoke script.
- No production behavior claims are made beyond what the script verifies.

### 6. Inspect Logs

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml logs --tail=200
```

Expected result:

- No unexpected fatal errors, restart loops, database connection failures, or repeated serialization errors.
- Any warnings are reviewed and classified.

For a focused service check:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml logs --tail=200 <service-name>
```

### 7. Stop The Stack

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml down
```

Expected result:

- All compose-managed containers stop cleanly.

## Cleanup Commands

Use normal cleanup first:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml down
```

Remove compose volumes when you want a clean local stack:

```bash
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml down -v
```

Aggressive Docker cleanup:

```bash
docker system prune -af
docker volume prune -f
```

Warning: the aggressive cleanup commands remove unused images, build cache, containers, networks, and volumes. Do not run them if you need those Docker resources for other projects.

## Troubleshooting

### Docker Is Not Reachable

Symptoms:

- `Cannot connect to the Docker daemon`
- Testcontainers cannot find a Docker environment

Actions:

- Start Docker Desktop.
- Re-run `docker version`.
- Confirm the current shell has access to Docker.

### Port Conflict

Symptoms:

- Compose service fails to bind a port.

Actions:

- Identify the process using the port.
- Stop the conflicting process or adjust local compose configuration.

### Disk Space Exhausted

Symptoms:

- Image build fails.
- Pull/build errors mention no space left.

Actions:

```bash
docker system df
docker system prune -af
docker volume prune -f
```

### Maven Verify Fails In Testcontainers

Actions:

- Confirm Java 21 is active.
- Confirm Docker is reachable from Maven.
- Re-run only the failing module when practical.
- Review `target/surefire-reports` and `target/failsafe-reports`.

### Smoke Test Fails

Actions:

- Check compose status with `docker compose ... ps`.
- Inspect logs for telemetry ingestion, MQTT/Kafka bridge, RUL, risk, agent, notification, audit, BFF, and gateway services.
- Confirm the smoke script environment file is correct.
- Do not mark full-stack validation complete until the failure is understood and fixed or explicitly documented.

## Result Recording

Record the final result in `docs/V2_RELEASE_CHECKLIST.md`.

Docker/Testcontainers status:

- `NOT YET RUN`
- `PASS`
- `FAIL`

Do not mark `PASS` unless image build, stack startup, Maven verify, applicable smoke checks, and log review have completed.

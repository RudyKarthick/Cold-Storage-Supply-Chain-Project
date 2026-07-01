# V2 No-Docker Smoke Test Report

## Date

YYYY-MM-DD

## Branch

`v2-development`

## Commit

`<git commit sha>`

## Commands Run

```bash
./scripts/smoke-v2-local.sh
```

Expanded workflow:

- `./scripts/test-fast.sh`
- `python3 deploy/replay/replay_runner.py deploy/replay/scenarios/temp-excursion-basic.json --dry-run --no-wait --replay-run-id smoke-v2-temp-excursion --operator local-smoke`
- `python3 deploy/simulator/simulator.py --scenario temperature-excursion --seed 202 --event-count 8 --dry-run`
- `python3 deploy/replay/replay_runner.py deploy/replay/scenarios/simulator-normal-journey.json --dry-run --no-wait --replay-run-id smoke-v2-simulator-normal --operator local-smoke`

## Result

- Overall result: `PASS` / `FAIL`
- Fast no-Docker validation: `PASS` / `FAIL`
- Replay temp-excursion-basic dry-run: `PASS` / `FAIL`
- Simulator temperature-excursion dry-run: `PASS` / `FAIL`
- Simulator fixture to replay dry-run: `PASS` / `FAIL`
- Frontend mock-mode validation: covered by `scripts/test-fast.sh`

## Known Limitations

- This is a local no-Docker smoke test only.
- It does not start Docker Compose.
- It does not run Testcontainers-backed verification.
- It does not publish to a real MQTT broker.
- It does not require or validate Kafka, Postgres, Keycloak, MLflow, or backend service startup.
- It does not prove end-to-end production behavior.

## Docker Verification Status

- Docker/Testcontainers verification status: `NOT RUN` / `PASS` / `FAIL`
- Docker command, if run separately:

```bash
mvn verify
docker compose --env-file deploy/.env.example -f deploy/docker-compose.yml up -d
ENV_FILE=deploy/.env.example deploy/smoke/smoke-test.sh
```

Notes:

- Do not mark Docker verification as complete unless Docker/Testcontainers checks were actually run.

# V2 Local No-Docker Performance Report

## Date

2026-07-01T06:55:39Z

## Branch

`v2-development`

## Commit

`0735301`

## Machine / Environment Note

Darwin Rudys-MacBook-Air.local 24.6.0 Darwin Kernel Version 24.6.0: Mon Jul 14 11:30:34 PDT 2025; root:xnu-11417.140.69~1/RELEASE_ARM64_T8103 arm64

## Benchmark Commands

- `./scripts/test-fast.sh`
- `./scripts/smoke-v2-local.sh`
- `python3 deploy/replay/replay_runner.py deploy/replay/scenarios/temp-excursion-basic.json --dry-run --no-wait --replay-run-id benchmark-v2-temp-excursion --operator local-benchmark`
- `python3 deploy/simulator/simulator.py --scenario temperature-excursion --seed 202 --event-count 8 --dry-run`
- `python3 deploy/simulator/simulator.py --scenario temperature-excursion --seed 202 --event-count 8 --output-json /var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/temperature-excursion.json`
- `cd web/console && npm run build`

## Elapsed Times

| Benchmark | Elapsed Seconds | Log |
| --- | ---: | --- |
| Fast no-Docker validation total runtime | 46.899 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/test-fast.log` |
| V2 local smoke total runtime | 46.841 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/smoke-v2-local.log` |
| Replay temp-excursion-basic dry-run | 0.120 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/replay-temp-excursion-basic.log` |
| Simulator temperature-excursion dry-run | 0.107 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/simulator-temperature-excursion-dry-run.log` |
| Simulator temperature-excursion JSON output | 0.109 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/simulator-temperature-excursion-json.log` |
| Frontend production build | 6.796 | `/var/folders/jp/7h9544rn03vd9140yyfy8w8w0000gn/T//cco-v2-benchmark/frontend-build.log` |

## Interpretation

These timings are approximate local-development measurements for the current checkout. They are useful for spotting large regressions in no-Docker developer workflows, not for proving production latency, throughput, or scalability.

The `test-fast.sh` and `smoke-v2-local.sh` measurements intentionally include overlapping work because the smoke workflow is release-style orchestration over the fast lane plus replay/simulator dry-runs.

## Known Limitations

- Local machine load, caches, JVM warmup, Python virtualenv state, and Node/npm cache state can materially affect results.
- Docker Compose, Testcontainers, Kafka, Postgres, Keycloak, MLflow, and backend service startup are not measured.
- MQTT publish throughput is not measured; replay and simulator checks are dry-run only.
- Frontend build timing is a local Vite production build timing only.
- Results are overwritten each time `scripts/benchmark-v2-local.sh` runs.

## Scope Statement

This is local no-Docker benchmark evidence only. It is not production performance testing and does not claim Docker/Testcontainers performance.

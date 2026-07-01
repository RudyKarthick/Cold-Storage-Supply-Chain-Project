#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REPORT_PATH="${ROOT_DIR}/docs/V2_PERFORMANCE_REPORT.md"
LOG_DIR="${TMPDIR:-/tmp}/cco-v2-benchmark"
NVM_NODE="${HOME}/.nvm/versions/node/v20.19.5/bin/node"

declare -a RESULT_NAMES=()
declare -a RESULT_COMMANDS=()
declare -a RESULT_SECONDS=()
declare -a RESULT_LOGS=()

section() {
  printf '\n==> %s\n' "$1"
}

timestamp_ms() {
  python3 -c 'import time; print(int(time.time() * 1000))'
}

elapsed_seconds() {
  local start_ms="$1"
  local end_ms="$2"
  python3 - "$start_ms" "$end_ms" <<'PY'
import sys
start_ms = int(sys.argv[1])
end_ms = int(sys.argv[2])
print(f"{(end_ms - start_ms) / 1000:.3f}")
PY
}

record_result() {
  RESULT_NAMES+=("$1")
  RESULT_COMMANDS+=("$2")
  RESULT_SECONDS+=("$3")
  RESULT_LOGS+=("$4")
}

run_benchmark() {
  local name="$1"
  local command_text="$2"
  local log_file="$3"
  shift 3

  section "$name"
  printf 'COMMAND: %s\n' "$command_text"
  local start_ms
  local end_ms
  local seconds
  start_ms="$(timestamp_ms)"
  if "$@" >"$log_file" 2>&1; then
    end_ms="$(timestamp_ms)"
    seconds="$(elapsed_seconds "$start_ms" "$end_ms")"
    printf 'PASS: %s completed in %ss\n' "$name" "$seconds"
    record_result "$name" "$command_text" "$seconds" "$log_file"
  else
    local exit_code="$?"
    printf 'FAIL: %s exited with code %s\n' "$name" "$exit_code" >&2
    printf 'LOG: %s\n' "$log_file" >&2
    exit "$exit_code"
  fi
}

frontend_build() {
  cd "${ROOT_DIR}/web/console"
  if command -v npm >/dev/null 2>&1; then
    npm run build
  elif [[ -x "${NVM_NODE}" ]]; then
    "${NVM_NODE}" ./node_modules/typescript/bin/tsc -b
    "${NVM_NODE}" ./node_modules/vite/bin/vite.js build
  else
    echo "npm was not found and fallback Node binary is unavailable: ${NVM_NODE}" >&2
    return 1
  fi
}

write_report() {
  local date_value="$1"
  local branch="$2"
  local commit="$3"
  local environment_note="$4"

  mkdir -p "$(dirname "$REPORT_PATH")"
  {
    printf '# V2 Local No-Docker Performance Report\n\n'
    printf '## Date\n\n'
    printf '%s\n\n' "$date_value"
    printf '## Branch\n\n'
    printf '`%s`\n\n' "$branch"
    printf '## Commit\n\n'
    printf '`%s`\n\n' "$commit"
    printf '## Machine / Environment Note\n\n'
    printf '%s\n\n' "$environment_note"
    printf '## Benchmark Commands\n\n'
    for index in "${!RESULT_NAMES[@]}"; do
      printf '%s\n' "- \`${RESULT_COMMANDS[$index]}\`"
    done
    printf '\n## Elapsed Times\n\n'
    printf '| Benchmark | Elapsed Seconds | Log |\n'
    printf '| --- | ---: | --- |\n'
    for index in "${!RESULT_NAMES[@]}"; do
      printf '| %s | %s | `%s` |\n' "${RESULT_NAMES[$index]}" "${RESULT_SECONDS[$index]}" "${RESULT_LOGS[$index]}"
    done
    printf '\n## Interpretation\n\n'
    printf 'These timings are approximate local-development measurements for the current checkout. They are useful for spotting large regressions in no-Docker developer workflows, not for proving production latency, throughput, or scalability.\n\n'
    printf 'The `test-fast.sh` and `smoke-v2-local.sh` measurements intentionally include overlapping work because the smoke workflow is release-style orchestration over the fast lane plus replay/simulator dry-runs.\n\n'
    printf '## Known Limitations\n\n'
    printf '%s\n' '- Local machine load, caches, JVM warmup, Python virtualenv state, and Node/npm cache state can materially affect results.'
    printf '%s\n' '- Docker Compose, Testcontainers, Kafka, Postgres, Keycloak, MLflow, and backend service startup are not measured.'
    printf '%s\n' '- MQTT publish throughput is not measured; replay and simulator checks are dry-run only.'
    printf '%s\n' '- Frontend build timing is a local Vite production build timing only.'
    printf '%s\n\n' '- Results are overwritten each time `scripts/benchmark-v2-local.sh` runs.'
    printf '## Scope Statement\n\n'
    printf 'This is local no-Docker benchmark evidence only. It is not production performance testing and does not claim Docker/Testcontainers performance.\n'
  } > "$REPORT_PATH"
}

cd "$ROOT_DIR"
mkdir -p "$LOG_DIR"

DATE_VALUE="$(date -u '+%Y-%m-%dT%H:%M:%SZ')"
BRANCH="$(git rev-parse --abbrev-ref HEAD 2>/dev/null || printf 'unknown')"
COMMIT="$(git rev-parse --short HEAD 2>/dev/null || printf 'unknown')"
ENVIRONMENT_NOTE="$(uname -a)"

run_benchmark \
  "Fast no-Docker validation total runtime" \
  "./scripts/test-fast.sh" \
  "${LOG_DIR}/test-fast.log" \
  ./scripts/test-fast.sh

run_benchmark \
  "V2 local smoke total runtime" \
  "./scripts/smoke-v2-local.sh" \
  "${LOG_DIR}/smoke-v2-local.log" \
  ./scripts/smoke-v2-local.sh

run_benchmark \
  "Replay temp-excursion-basic dry-run" \
  "python3 deploy/replay/replay_runner.py deploy/replay/scenarios/temp-excursion-basic.json --dry-run --no-wait --replay-run-id benchmark-v2-temp-excursion --operator local-benchmark" \
  "${LOG_DIR}/replay-temp-excursion-basic.log" \
  python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/temp-excursion-basic.json \
  --dry-run \
  --no-wait \
  --replay-run-id benchmark-v2-temp-excursion \
  --operator local-benchmark

run_benchmark \
  "Simulator temperature-excursion dry-run" \
  "python3 deploy/simulator/simulator.py --scenario temperature-excursion --seed 202 --event-count 8 --dry-run" \
  "${LOG_DIR}/simulator-temperature-excursion-dry-run.log" \
  python3 deploy/simulator/simulator.py \
  --scenario temperature-excursion \
  --seed 202 \
  --event-count 8 \
  --dry-run

run_benchmark \
  "Simulator temperature-excursion JSON output" \
  "python3 deploy/simulator/simulator.py --scenario temperature-excursion --seed 202 --event-count 8 --output-json ${LOG_DIR}/temperature-excursion.json" \
  "${LOG_DIR}/simulator-temperature-excursion-json.log" \
  python3 deploy/simulator/simulator.py \
  --scenario temperature-excursion \
  --seed 202 \
  --event-count 8 \
  --output-json "${LOG_DIR}/temperature-excursion.json"

run_benchmark \
  "Frontend production build" \
  "cd web/console && npm run build" \
  "${LOG_DIR}/frontend-build.log" \
  frontend_build

write_report "$DATE_VALUE" "$BRANCH" "$COMMIT" "$ENVIRONMENT_NOTE"

section "Benchmark report written"
printf '%s\n' "$REPORT_PATH"

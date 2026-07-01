#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

section() {
  printf '\n==> %s\n' "$1"
}

pass() {
  printf 'PASS: %s\n' "$1"
}

fail() {
  local title="$1"
  local exit_code="$2"
  printf 'FAIL: %s exited with code %s\n' "$title" "$exit_code" >&2
  exit "$exit_code"
}

run_section() {
  local title="$1"
  shift
  section "$title"
  if "$@"; then
    pass "$title"
  else
    fail "$title" "$?"
  fi
}

cd "$ROOT_DIR"

run_section "Fast no-Docker validation" ./scripts/test-fast.sh

run_section "Replay temp-excursion-basic dry-run" \
  python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/temp-excursion-basic.json \
  --dry-run \
  --no-wait \
  --replay-run-id smoke-v2-temp-excursion \
  --operator local-smoke

run_section "Simulator temperature-excursion dry-run" \
  python3 deploy/simulator/simulator.py \
  --scenario temperature-excursion \
  --seed 202 \
  --event-count 8 \
  --dry-run

run_section "Simulator fixture to replay dry-run" \
  python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/simulator-normal-journey.json \
  --dry-run \
  --no-wait \
  --replay-run-id smoke-v2-simulator-normal \
  --operator local-smoke

section "Frontend mock-mode validation"
printf 'PASS: covered by scripts/test-fast.sh console component tests and TypeScript/Vite build\n'
printf 'INFO: no Docker, backend services, MQTT broker, or Keycloak were required\n'

section "V2 local no-Docker smoke complete"

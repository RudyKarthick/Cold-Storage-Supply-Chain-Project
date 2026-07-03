#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NVM_NODE="${HOME}/.nvm/versions/node/v20.19.5/bin/node"

section() {
  printf '\n==> %s\n' "$1"
}

python_for_rul() {
  if [[ -x "${ROOT_DIR}/rul-service/.venv/bin/python" ]]; then
    printf '%s\n' "${ROOT_DIR}/rul-service/.venv/bin/python"
  else
    printf '%s\n' "python3"
  fi
}

section "Java/Spring unit tests"
cd "${ROOT_DIR}"
mvn test

section "RUL service pytest"
cd "${ROOT_DIR}/rul-service"
"$(python_for_rul)" -m pytest -q

section "Incident replay unit/regression tests"
cd "${ROOT_DIR}"
python3 -m unittest discover -s deploy/replay/tests

section "Telemetry simulator unit tests"
cd "${ROOT_DIR}"
python3 -m unittest discover -s deploy/simulator/tests

section "V3 prediction fixture validation"
cd "${ROOT_DIR}"
python3 scripts/validate_v3_prediction_fixtures.py
python3 -m unittest scripts/test_v3_prediction_fixture_validation.py

section "V3 prediction baseline trainer tests"
cd "${ROOT_DIR}"
python3 -m unittest scripts/test_v3_prediction_baseline.py
python3 -m unittest scripts/test_v3_prediction_artifact_validation.py scripts/test_v3_prediction_promotion.py
python3 -m unittest scripts/test_v3_prediction_replay_validation.py
python3 -m unittest scripts/test_v3_prediction_governance_report.py

section "Console component tests"
cd "${ROOT_DIR}/web/console"
if [[ -x "${NVM_NODE}" ]]; then
  "${NVM_NODE}" ./node_modules/vitest/vitest.mjs run
elif command -v npm >/dev/null 2>&1; then
  npm run test:run
else
  echo "npm was not found and fallback Node binary is unavailable: ${NVM_NODE}" >&2
  exit 1
fi

section "Console TypeScript/Vite build"
cd "${ROOT_DIR}/web/console"
if [[ -x "${NVM_NODE}" ]]; then
  "${NVM_NODE}" ./node_modules/typescript/bin/tsc -b
  "${NVM_NODE}" ./node_modules/vite/bin/vite.js build
elif command -v npm >/dev/null 2>&1; then
  npm run build
else
  echo "npm was not found and fallback Node binary is unavailable: ${NVM_NODE}" >&2
  exit 1
fi

section "Fast no-Docker validation complete"

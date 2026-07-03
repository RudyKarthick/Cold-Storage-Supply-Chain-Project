# V3 Phase 4 Validation Checklist

Use this checklist before claiming Phase 4 complete.

## Runtime Behavior

- [ ] Existing V2 decision path remains unchanged.
- [ ] No recommendation executes automatically.
- [ ] No decision ledger records are overwritten by advisory recommendations.
- [ ] HITL indicators remain visible.
- [ ] Guardrail-blocked recommendations are non-executable.
- [ ] Kill switch behavior remains unchanged.

## API and UI

- [ ] `POST /v3/decision-intelligence/recommendations` returns `advisoryOnly=true`.
- [ ] Agent-service response returns `executable=false`.
- [ ] BFF proxy preserves advisory warnings.
- [ ] React `V3 Recommendations` page shows advisory-only warnings.
- [ ] Decision Center shows current decision versus advisory recommendation when metadata exists.
- [ ] Analytics advisory sections are labeled advisory-only.

## Replay and Audit

- [ ] Replay `--advisory-comparison` runs in dry-run mode.
- [ ] Replay comparison does not alter MQTT telemetry payloads.
- [ ] Replay output includes `historyMutated=false`.
- [ ] Advisory metadata is distinguished from executed decision records.
- [ ] Persistent advisory audit storage is not claimed unless implemented later.

## Documentation

- [ ] `docs/V3_PHASE_4E_RUNTIME_ADVISORY_INTEGRATION.md` exists.
- [ ] `docs/V3_PHASE_4_COMPLETION_REPORT.md` exists.
- [ ] `docs/V3_PHASE_4_VALIDATION_CHECKLIST.md` exists.
- [ ] `docs/V3_IMPLEMENTATION_PLAN.md` reflects Phase 4 completion.
- [ ] `docs/V3_ARCHITECTURE.md` documents advisory runtime boundaries.
- [ ] `docs/V3_FEATURE_MATRIX.md` separates V3 advisory capability from future automation.
- [ ] `CHANGELOG.md` includes Phase 4E.

## Validation Commands

```bash
mvn test
cd rul-service && ./.venv/bin/python -m pytest -q
cd web/console && npm run test:run
cd web/console && npm run build
./scripts/test-fast.sh
```

## Known Limitations

- Advisory recommendations are not persisted as production audit records yet.
- Advisory analytics depend on available recommendation metadata.
- Replay comparison is metadata-driven and dry-run only.
- No production recommendation optimization is claimed.

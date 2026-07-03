# V3 Phase 4E Runtime Advisory Integration

Phase 4E makes advisory Decision Intelligence visible across the operator experience without changing the V2 runtime decision path.

## What Was Added

- Decision Center comparison panel:
  - current decision,
  - advisory recommendation,
  - difference summary,
  - confidence,
  - policy factors,
  - guardrail/HITL state,
  - explanation.
- Analytics advisory metrics:
  - recommendation frequency,
  - recommendation categories,
  - policy usage,
  - HITL frequency,
  - guardrail blocks,
  - advisory confidence distribution.
- Replay dry-run advisory comparison:
  - `deploy/replay/replay_runner.py --advisory-comparison`
  - prints historical decision versus current advisory recommendation metadata.
- Agent recommendation response metadata:
  - `auditSeparationPreserved=true`
  - `auditRecordType=ADVISORY_RECOMMENDATION_METADATA_ONLY`

## Safety Boundaries

- No live decisions are replaced.
- No recommendations are executed.
- No decision ledger records are overwritten.
- Replay comparison does not mutate history.
- Analytics remain read-only.
- HITL, guardrails, kill switch, and audit boundaries remain intact.
- No Docker, database, event schema, or LLM dependency changes were introduced.

## Audit Separation

Phase 4E does not add persistent advisory audit storage. It defines and exposes the separation contract:

- executed decisions remain actual operational records,
- advisory recommendations are metadata-only previews,
- response metadata identifies advisory records separately,
- future persistence must store advisory recommendation metadata without overwriting executed decisions.

## Replay Comparison

Replay scenarios may include `advisoryComparisons` metadata. The runner can print this during dry-run mode for review:

```bash
python3 deploy/replay/replay_runner.py \
  deploy/replay/scenarios/temp-excursion-basic.json \
  --dry-run \
  --no-wait \
  --advisory-comparison
```

The comparison output is not included in MQTT telemetry payloads.

## Limitations

- Advisory analytics are available only when recommendation metadata exists.
- Replay comparisons are scenario metadata, not full historical state reconstruction.
- Audit integration is a contract and UI/API visibility layer, not persistent advisory audit storage.
- This is not production decision automation.

## Completion Criteria

- Operators can compare current decisions with advisory recommendations.
- Analytics can report advisory recommendation activity.
- Replay can dry-run advisory comparison metadata.
- Advisory metadata is explicitly separated from executed decision records.
- Existing runtime behavior remains unchanged.

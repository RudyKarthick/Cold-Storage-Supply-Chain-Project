# V3 Phase 3D: Prediction Fixture Validation

Status: documentation and validation-tooling slice only. No models, runtime prediction behavior, APIs, databases, feature stores, or ML libraries are introduced by this phase.

## Purpose

Phase 3D makes the Phase 3C synthetic prediction fixtures machine-validated. The goal is to prevent future predictive-intelligence work from building on broken fixture data, undocumented linkage assumptions, invalid labels, or obvious time-window leakage.

The validation tooling is isolated from runtime services and is used only by local checks/tests.

## Validation Tooling

The validator lives at:

```text
scripts/validate_v3_prediction_fixtures.py
```

The broken-fixture tests live at:

```text
scripts/test_v3_prediction_fixture_validation.py
```

The validator checks the default fixture directory:

```text
docs/fixtures/v3/prediction/
```

It can also validate an alternate directory:

```bash
python3 scripts/validate_v3_prediction_fixtures.py --fixtures-dir /path/to/prediction-fixtures
```

## Validation Coverage

The validator checks:

- required columns for each CSV file
- duplicate IDs where tables define an ID column
- missing references across telemetry, labels, incidents, replay runs, approvals, decisions, and domain context
- valid prediction targets
- expected label names for each prediction target
- valid telemetry feature windows
- valid label horizon ordering
- obvious leakage-like columns in telemetry features
- consistent shipment/container linkage
- consistent shipment/customer linkage for decisions
- valid synthetic provenance: `dataOrigin=SIMULATED`
- fixture flags: `fixtureBacked=true`
- production boundary: `productionData=false`
- required scenario coverage for normal, warning, critical, recovered, SLA-risk, and telemetry-loss shipments

## Broken Fixture Tests

The unittest file creates temporary fixture copies and intentionally breaks them. It verifies that validation fails for:

- duplicate IDs
- missing shipment references
- invalid prediction targets
- invalid telemetry windows
- leakage-like feature columns

Broken examples are generated in temporary directories so the committed fixture set remains valid.

## Fast Lane Integration

`scripts/test-fast.sh` now includes:

```bash
python3 scripts/validate_v3_prediction_fixtures.py
python3 -m unittest scripts/test_v3_prediction_fixture_validation.py
```

This keeps prediction fixture validation in the no-Docker fast lane without requiring backend services, Docker, databases, MQTT, Kafka, or ML dependencies.

## Boundaries

Phase 3D does not:

- implement prediction models
- train models
- change runtime prediction behavior
- expose APIs
- add databases or feature stores
- introduce ML libraries
- change RUL, risk, telemetry, agent, guardrail, or event schemas
- claim production prediction quality

The fixtures remain fictional, Miami-Dade reference data only.

## Future Use

Future Phase 3 work may extend this validator into:

- schema version validation
- CSV-to-JSON dataset conversion checks
- leakage-rule expansion
- feature-window validation across multiple windows
- dataset-builder contract tests
- replay-linked prediction regression tests

Those future steps should remain separate from production prediction behavior until explicitly approved.

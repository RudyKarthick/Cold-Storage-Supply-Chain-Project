# V3 Phase 3J Prediction Explainability

Phase 3J adds deterministic explanation metadata to the disabled-by-default V3 prediction inference endpoint:

```http
POST /v3/predictions/infer
```

This phase does not change the existing RUL `/predict` endpoint, risk evaluation, agent decisions, telemetry processing, Docker configuration, or storage. It does not make V3 prediction active by default.

## Purpose

Phase 3I made synthetic baseline prediction scores visible under an explicit V3 endpoint. Phase 3J makes those scores easier to review by adding rule-based explanations for each prediction target.

The goal is operator transparency, not model attribution.

## Explanation Scope

Each prediction target now includes an `explanation` object with:

- `summary`
- `topSignals`
- `confidenceReason`
- `businessInterpretation`
- `limitations`
- `recommendedOperatorReview`
- `evidenceFieldsUsed`

The explanation is deterministic and built from:

- the prediction target,
- the baseline artifact rate,
- the synthetic artifact metadata,
- the submitted feature vector,
- the requested time horizon when provided.

## Not SHAP

Phase 3J does not add SHAP, LIME, feature attribution, gradient attribution, learned model explanations, or production ML explainability.

The current baseline score is still the observed synthetic label rate from Phase 3E/3F artifacts. Input features are used only to populate review evidence and operator-facing signal context. They do not alter the baseline score.

## Target Signal Groups

The explanation builder maps each target to relevant feature names from the Phase 3H feature vector:

| Target | Evidence Signals |
| --- | --- |
| `temperature_excursion_probability` | temperature mean/max/slope/deviation, recent alerts |
| `sla_breach_probability` | SLA remaining, customer priority, alert count, intervention count |
| `spoilage_risk` | temperature, humidity, commodity sensitivity, alert count |
| `telemetry_loss_probability` | packet frequency, missing intervals, duplicate packets, battery trend |

If expected fields are absent, the explanation includes a limitation noting that evidence is limited.

## Safety Boundary

Phase 3J preserves:

- `fixtureBacked=true`
- `productionData=false`
- `trainingData=synthetic`
- baseline/reference warning text
- disabled-by-default V3 prediction behavior
- leakage-field rejection
- existing `/predict` behavior

Predictions remain separate from risk transitions, agent decisions, guardrails, HITL approvals, and alerting.

## Example Shape

```json
{
  "predictionTargets": {
    "temperature_excursion_probability": {
      "predictionScore": 0.5,
      "confidence": 0.6,
      "explanation": {
        "summary": "temperature_excursion_probability is 0.500 over 24 hours using a deterministic synthetic baseline observed-rate rule.",
        "topSignals": [
          {
            "feature": "temperature_rolling_mean_c",
            "value": 5.5,
            "interpretation": "Thermal feature included as evidence for temperature or spoilage review."
          }
        ],
        "confidenceReason": "Confidence 0.600 is derived from baseline certainty around score 0.500 and synthetic support of 3/6 positive labels.",
        "businessInterpretation": "Operators should review whether thermal conditions are trending toward commodity limits within the requested horizon.",
        "limitations": [
          "Synthetic baseline reference only; not production ML and not SHAP/model attribution."
        ],
        "recommendedOperatorReview": "Review the prediction with current telemetry, domain context, alerts, and operator judgment. Do not treat this synthetic baseline as an autonomous decision.",
        "evidenceFieldsUsed": {
          "temperature_rolling_mean_c": 5.5
        }
      }
    }
  }
}
```

## Validation

Validated by RUL-service tests covering:

- explanation presence for every target,
- populated top signals when matching features exist,
- safe missing-evidence limitations,
- leakage-like feature rejection,
- disabled endpoint inactive response,
- unchanged `/predict` behavior.

Validation commands:

```bash
cd rul-service
./.venv/bin/python -m pytest -q

cd ..
./scripts/test-fast.sh
```

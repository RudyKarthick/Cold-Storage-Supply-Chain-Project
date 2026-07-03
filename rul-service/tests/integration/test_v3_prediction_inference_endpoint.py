from __future__ import annotations

from pathlib import Path

from fastapi import FastAPI
from fastapi.testclient import TestClient

from rul_service.api.routes import router
from rul_service.inference.v3_prediction_artifact_status import (
    DisabledV3PredictionStatusProvider,
    V3PredictionArtifactStatusProvider,
)
from tests.integration.test_v3_prediction_health_endpoint import write_prediction_artifacts


def test_v3_prediction_infer_returns_inactive_when_disabled() -> None:
    app = app_with_provider(DisabledV3PredictionStatusProvider())

    with TestClient(app) as client:
        response = client.post("/v3/predictions/infer", json={"features": {"temperature_rolling_mean_c": 4.0}})

    assert response.status_code == 200
    body = response.json()
    assert body["active"] is False
    assert body["enabled"] is False
    assert body["predictionTargets"] == {}
    assert body["fallback"] == {"active": True, "reason": "v3_prediction_disabled"}
    assert body["runtimeServing"] is False


def test_v3_prediction_infer_returns_baseline_scores_when_artifact_loaded(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.post(
            "/v3/predictions/infer",
            json={
                "features": {
                    "temperature_rolling_mean_c": 5.5,
                    "telemetry_missing_interval_count": 1,
                },
                "time_horizon_hours": 24,
            },
        )

    assert response.status_code == 200
    body = response.json()
    assert body["active"] is True
    assert body["enabled"] is True
    assert body["fixtureBacked"] is True
    assert body["productionData"] is False
    assert body["runtimeServing"] is True
    assert body["metadata"]["runtimeServing"] is True
    assert body["metadata"]["artifactVersion"] == "baseline-test"
    assert "Baseline synthetic reference inference only" in body["warning"]
    target = body["predictionTargets"]["temperature_excursion_probability"]
    assert target["predictionScore"] == 0.5
    assert target["timeHorizonHours"] == 24
    assert target["supportingEvidence"]["featureCountReceived"] == 2
    assert target["explanation"]["summary"].startswith("temperature_excursion_probability is 0.500")
    assert target["explanation"]["evidenceFieldsUsed"]["temperature_rolling_mean_c"] == 5.5
    assert target["explanation"]["topSignals"][0]["feature"] == "temperature_rolling_mean_c"
    assert "Synthetic baseline reference only" in target["explanation"]["limitations"][0]


def test_v3_prediction_infer_includes_explanations_for_every_target(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.post(
            "/v3/predictions/infer",
            json={
                "features": {
                    "temperature_rolling_mean_c": 7.0,
                    "temperature_rolling_max_c": 9.0,
                    "humidity_rolling_mean_pct": 90.0,
                    "telemetry_missing_interval_count": 2.0,
                    "shipment_sla_remaining_hours": 4.0,
                    "shipment_customer_priority_score": 3.0,
                    "battery_discharge_trend_v_per_hour": -0.05,
                }
            },
        )

    assert response.status_code == 200
    targets = response.json()["predictionTargets"]
    assert set(targets) == {
        "temperature_excursion_probability",
        "sla_breach_probability",
        "spoilage_risk",
        "telemetry_loss_probability",
    }
    for target in targets.values():
        explanation = target["explanation"]
        assert explanation["summary"]
        assert explanation["businessInterpretation"]
        assert explanation["confidenceReason"]
        assert explanation["recommendedOperatorReview"]
        assert explanation["limitations"]
        assert "evidenceFieldsUsed" in explanation


def test_v3_prediction_infer_explanation_handles_missing_evidence(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.post("/v3/predictions/infer", json={"features": {}})

    assert response.status_code == 200
    explanation = response.json()["predictionTargets"]["spoilage_risk"]["explanation"]
    assert explanation["topSignals"] == []
    assert explanation["evidenceFieldsUsed"] == {}
    assert any("Evidence is limited" in limitation for limitation in explanation["limitations"])


def test_v3_prediction_infer_returns_inactive_when_artifact_invalid(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    (tmp_path / "baseline_model.json").write_text("{not-json", encoding="utf-8")
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.post("/v3/predictions/infer", json={"features": {"temperature_rolling_mean_c": 4.0}})

    assert response.status_code == 200
    body = response.json()
    assert body["active"] is False
    assert body["fallback"]["reason"] == "v3_prediction_artifacts_invalid"
    assert body["runtimeServing"] is False
    assert "baseline_model.json: invalid JSON" in body["validationErrors"]


def test_v3_prediction_infer_rejects_leakage_feature_names(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.post(
            "/v3/predictions/infer",
            json={"features": {"actual_spoilage_outcome": 1.0}},
        )

    assert response.status_code == 400
    assert "leakage-like feature names" in response.json()["detail"]


def test_v3_prediction_infer_rejects_invalid_payload_shape() -> None:
    app = app_with_provider(DisabledV3PredictionStatusProvider())

    with TestClient(app) as client:
        response = client.post("/v3/predictions/infer", json={"features": ["not", "a", "map"]})

    assert response.status_code == 422


def app_with_provider(provider: object) -> FastAPI:
    app = FastAPI()
    app.state.v3_prediction_status_provider = provider
    app.include_router(router)
    return app

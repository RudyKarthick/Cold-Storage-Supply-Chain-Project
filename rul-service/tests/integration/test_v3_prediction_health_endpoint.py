from __future__ import annotations

import json
from pathlib import Path

from fastapi import FastAPI
from fastapi.testclient import TestClient

from rul_service.api.routes import router
from rul_service.config import Settings
from rul_service.inference.v3_prediction_artifact_status import (
    DisabledV3PredictionStatusProvider,
    V3PredictionArtifactStatusProvider,
)


def test_v3_prediction_health_reports_disabled_scaffold() -> None:
    app = app_with_provider(DisabledV3PredictionStatusProvider())

    with TestClient(app) as client:
        response = client.get("/v3/predictions/health")

    assert response.status_code == 200
    body = response.json()
    assert body["enabled"] is False
    assert body["artifact"]["loaded"] is False
    assert body["fallback"] == {"active": True, "reason": "v3_prediction_disabled"}
    assert body["inferenceAvailable"] is False


def test_v3_prediction_health_reports_valid_loaded_artifacts(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.get("/v3/predictions/health")

    assert response.status_code == 200
    body = response.json()
    assert body["enabled"] is True
    assert body["artifact"] == {"configured": True, "exists": True, "loaded": True}
    assert body["metadata"]["fixtureBacked"] is True
    assert body["metadata"]["productionData"] is False
    assert body["metadata"]["modelType"] == "baseline"
    assert body["metadata"]["trainingData"] == "synthetic"
    assert body["metadata"]["runtimeServing"] is False
    assert body["metadata"]["artifactVersion"] == "baseline-test"
    assert "temperature_excursion_probability" in body["targetsAvailable"]
    assert body["fallback"] == {"active": False, "reason": None}
    assert body["inferenceAvailable"] is True


def test_v3_prediction_health_reports_missing_artifact_path() -> None:
    app = app_with_provider(V3PredictionArtifactStatusProvider(None))

    with TestClient(app) as client:
        response = client.get("/v3/predictions/health")

    assert response.status_code == 200
    body = response.json()
    assert body["enabled"] is True
    assert body["artifact"] == {"configured": False, "exists": False, "loaded": False}
    assert body["fallback"]["reason"] == "v3_prediction_artifact_path_not_configured"


def test_v3_prediction_health_reports_invalid_artifact_fallback(tmp_path: Path) -> None:
    write_prediction_artifacts(tmp_path)
    (tmp_path / "metrics.json").write_text("{not-json", encoding="utf-8")
    app = app_with_provider(V3PredictionArtifactStatusProvider(tmp_path))

    with TestClient(app) as client:
        response = client.get("/v3/predictions/health")

    assert response.status_code == 200
    body = response.json()
    assert body["enabled"] is True
    assert body["artifact"]["loaded"] is False
    assert body["fallback"]["reason"] == "v3_prediction_artifacts_invalid"
    assert body["targetsAvailable"] == []
    assert body["inferenceAvailable"] is False
    assert "metrics.json: invalid JSON" in body["validationErrors"]


def test_v3_prediction_settings_accept_exact_v3_env_names(monkeypatch, tmp_path: Path) -> None:
    monkeypatch.setenv("V3_PREDICTION_ENABLE", "true")
    monkeypatch.setenv("V3_PREDICTION_ARTIFACT_PATH", str(tmp_path))

    settings = Settings()

    assert settings.v3_prediction_enable is True
    assert settings.v3_prediction_artifact_path == str(tmp_path)


def app_with_provider(provider: object) -> FastAPI:
    app = FastAPI()
    app.state.v3_prediction_status_provider = provider
    app.include_router(router)
    return app


def write_prediction_artifacts(path: Path) -> None:
    metadata = {
        "artifactSchemaVersion": "v3-prediction-baseline-artifact-1",
        "artifactVersion": "baseline-test",
        "fixtureBacked": True,
        "productionData": False,
        "modelType": "baseline",
        "trainingData": "synthetic",
        "runtimeServing": False,
        "generatedAt": "2026-07-02T00:00:00Z",
    }
    targets = {
        "temperature_excursion_probability": {
            "baselineProbability": 0.5,
            "trainingRowCount": 6,
            "positiveCount": 3,
            "negativeCount": 3,
        },
        "sla_breach_probability": {
            "baselineProbability": 0.5,
            "trainingRowCount": 6,
            "positiveCount": 3,
            "negativeCount": 3,
        },
        "spoilage_risk": {
            "baselineProbability": 0.5,
            "trainingRowCount": 6,
            "positiveCount": 3,
            "negativeCount": 3,
        },
        "telemetry_loss_probability": {
            "baselineProbability": 0.5,
            "trainingRowCount": 6,
            "positiveCount": 3,
            "negativeCount": 3,
        },
    }
    (path / "baseline_model.json").write_text(
        json.dumps({"metadata": metadata, "targets": targets}),
        encoding="utf-8",
    )
    (path / "metrics.json").write_text(
        json.dumps({"metadata": metadata, "targets": targets}),
        encoding="utf-8",
    )
    (path / "feature_summary.json").write_text(
        json.dumps(
            {
                "metadata": metadata,
                "rowCount": 6,
                "features": {"temperatureMean": {"count": 6, "mean": 4.9, "min": 2.4, "max": 9.8}},
                "targetFeatureMeans": {target: {} for target in targets},
            }
        ),
        encoding="utf-8",
    )

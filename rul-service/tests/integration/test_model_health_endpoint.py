from __future__ import annotations

import json
from pathlib import Path

from fastapi import FastAPI
from fastapi.testclient import TestClient

from rul_service.api.routes import router
from rul_service.domain.models import FeatureVector
from rul_service.inference.baseline_artifact_loader import (
    ArtifactBackedModelRouter,
    DisabledModelStatusProvider,
    LocalBaselineArtifactLoader,
    MissingArtifactPathStatusProvider,
)
from rul_service.main import ConservativeRuntimeModel


def test_model_health_reports_disabled_loading() -> None:
    app = app_with_provider(DisabledModelStatusProvider())

    with TestClient(app) as client:
        response = client.get("/model/health")

    assert response.status_code == 200
    body = response.json()
    assert body["model_loading_enabled"] is False
    assert body["artifact_path"]["configured"] is False
    assert body["loaded_commodities"] == []
    assert body["deterministic_fallback"]["active"] is True


def test_model_health_reports_valid_loaded_artifact(tmp_path: Path) -> None:
    write_artifact(tmp_path, "salmon", intercept=80.0, coefficients={"time_in_transit_hours": -1.0})
    model = ArtifactBackedModelRouter(LocalBaselineArtifactLoader(tmp_path), ConservativeRuntimeModel())
    model.predict_hours(sample_features("salmon"))
    app = app_with_provider(model)

    with TestClient(app) as client:
        response = client.get("/model/health")

    assert response.status_code == 200
    body = response.json()
    assert body["model_loading_enabled"] is True
    assert body["artifact_path"] == {"configured": True, "exists": True}
    assert body["failed_commodity_loads"] == []
    assert body["loaded_commodities"][0]["commodity"] == "salmon"
    assert body["loaded_commodities"][0]["artifact_version"] == "baseline-json/v1"
    assert body["loaded_commodities"][0]["model_version"] == "cold-chain-rul-salmon:baseline-json/v1"


def test_model_health_reports_missing_artifact_path() -> None:
    app = app_with_provider(MissingArtifactPathStatusProvider())

    with TestClient(app) as client:
        response = client.get("/model/health")

    assert response.status_code == 200
    body = response.json()
    assert body["model_loading_enabled"] is True
    assert body["artifact_path"]["configured"] is False
    assert body["failed_commodity_loads"] == [
        {"commodity": "*", "reason": "model_artifact_path_not_configured"}
    ]
    assert body["deterministic_fallback"]["active"] is True


def test_model_health_reports_invalid_artifact_fallback(tmp_path: Path) -> None:
    (tmp_path / "salmon_baseline_model.json").write_text("{not-json", encoding="utf-8")
    model = ArtifactBackedModelRouter(LocalBaselineArtifactLoader(tmp_path), ConservativeRuntimeModel())
    model.predict_hours(sample_features("salmon"))
    app = app_with_provider(model)

    with TestClient(app) as client:
        response = client.get("/model/health")

    assert response.status_code == 200
    body = response.json()
    assert body["loaded_commodities"] == []
    assert body["failed_commodity_loads"] == [{"commodity": "salmon", "reason": "artifact_invalid"}]
    assert body["deterministic_fallback"]["active"] is True


def test_model_health_reports_registry_metadata_summary() -> None:
    provider = DisabledModelStatusProvider({
        "configured": True,
        "available": True,
        "schema_version": "rul-local-model-registry/v1",
        "commodities": [
            {
                "commodity": "salmon",
                "current_champion": {
                    "model_version": "cold-chain-rul-salmon:baseline-json/v1",
                    "artifact_version": "baseline-json/v1",
                    "training_timestamp": "2026-06-30T12:00:00Z",
                },
                "challenger_count": 1,
                "promotion_history_count": 2,
            }
        ],
    })
    app = app_with_provider(provider)

    with TestClient(app) as client:
        response = client.get("/model/health")

    assert response.status_code == 200
    body = response.json()
    assert body["registry_metadata"]["available"] is True
    assert body["registry_metadata"]["commodities"][0]["commodity"] == "salmon"
    assert "artifact_path" not in body["registry_metadata"]["commodities"][0]["current_champion"]


def app_with_provider(provider: object) -> FastAPI:
    app = FastAPI()
    app.state.model_status_provider = provider
    app.include_router(router)
    return app


def sample_features(commodity: str) -> FeatureVector:
    return FeatureVector(
        batch_id="batch-health",
        container_id="container-health",
        commodity_class=commodity,
        rolling_temp_mean_c=2.0,
        rolling_temp_variance=0.5,
        excursion_count=1,
        excursion_magnitude_c=2.5,
        degree_hours=3.0,
        thermal_dose=3.0,
        humidity_deviation=4.0,
        door_open_count=1,
        time_in_transit_hours=12.0,
    )


def write_artifact(tmp_path: Path, commodity: str, intercept: float, coefficients: dict[str, float]) -> None:
    payload = {
        "artifact_type": "linear_baseline_scaffold",
        "artifact_version": "baseline-json/v1",
        "data_contract_version": "rul-training/v1",
        "model_version": f"cold-chain-rul-{commodity}:baseline-json/v1",
        "model_name": f"cold-chain-rul-{commodity}",
        "commodity": commodity,
        "training_timestamp": "2026-06-30T12:00:00Z",
        "feature_columns": list(coefficients),
        "label_column": "remaining_useful_life_hours",
        "intercept": intercept,
        "coefficients": coefficients,
        "row_count": 2,
        "mae_hours": 0.0,
        "baseline_mae_hours": 1.0,
        "training_metrics": {
            "mae_hours": 0.0,
            "baseline_mae_hours": 1.0,
            "row_count": 2,
        },
        "runtime_inference_wired": False,
        "production_ready": False,
    }
    (tmp_path / f"{commodity}_baseline_model.json").write_text(json.dumps(payload), encoding="utf-8")

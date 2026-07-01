from __future__ import annotations

import json
from pathlib import Path
from types import SimpleNamespace

from rul_service.domain.models import FeatureVector
from rul_service.inference.baseline_artifact_loader import ArtifactBackedModelRouter, LocalBaselineArtifactLoader
from rul_service.main import ConservativeRuntimeModel, runtime_model_from_settings


def test_successful_model_load(tmp_path: Path, sample_features: FeatureVector) -> None:
    write_artifact(tmp_path, "salmon", intercept=100.0, coefficients={"time_in_transit_hours": -2.0})

    model = LocalBaselineArtifactLoader(tmp_path).load("salmon")

    assert model is not None
    assert model.commodity == "salmon"
    assert model.artifact_version == "baseline-json/v1"
    assert model.predict_hours(sample_features) == 76.0


def test_missing_artifact_returns_none(tmp_path: Path) -> None:
    model = LocalBaselineArtifactLoader(tmp_path).load("salmon")

    assert model is None


def test_corrupted_artifact_returns_none(tmp_path: Path) -> None:
    (tmp_path / "salmon_baseline_model.json").write_text("{not-json", encoding="utf-8")

    model = LocalBaselineArtifactLoader(tmp_path).load("salmon")

    assert model is None


def test_disabled_feature_flag_uses_conservative_runtime_model() -> None:
    settings = SimpleNamespace(enable_model_loading=False, model_artifact_path=None)

    model = runtime_model_from_settings(settings)

    assert isinstance(model, ConservativeRuntimeModel)


def test_router_falls_back_when_artifact_is_unavailable(
    tmp_path: Path,
    sample_features: FeatureVector,
) -> None:
    fallback = ConservativeRuntimeModel()
    router = ArtifactBackedModelRouter(LocalBaselineArtifactLoader(tmp_path), fallback)

    assert router.predict_hours(sample_features) == fallback.predict_hours(sample_features)


def test_runtime_model_uses_artifact_when_enabled(
    tmp_path: Path,
    sample_features: FeatureVector,
) -> None:
    write_artifact(tmp_path, "salmon", intercept=80.0, coefficients={"time_in_transit_hours": -1.0})
    settings = SimpleNamespace(enable_model_loading=True, model_artifact_path=str(tmp_path))

    model = runtime_model_from_settings(settings)

    assert model.predict_hours(sample_features) == 68.0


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
    (tmp_path / f"{commodity}_baseline_model.json").write_text(
        json.dumps(payload),
        encoding="utf-8",
    )

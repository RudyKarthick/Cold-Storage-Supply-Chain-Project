from __future__ import annotations

import json
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "training"))

import promote_model


def test_promotes_challenger_to_champion(tmp_path: Path) -> None:
    artifact = write_artifact(tmp_path, "salmon", "v1", mae=4.2)
    registry_path = tmp_path / "registry.json"

    registry = promote_model.promote(registry_path, artifact, operator="test")

    entry = registry["commodities"]["salmon"]
    assert entry["current_champion"]["model_version"] == "cold-chain-rul-salmon:v1"
    assert entry["available_challengers"] == []
    assert entry["promotion_history"][0]["action"] == "promote"
    assert registry_path.exists()


def test_rollback_restores_previous_champion(tmp_path: Path) -> None:
    registry_path = tmp_path / "registry.json"
    first = write_artifact(tmp_path, "salmon", "v1", mae=4.2)
    second = write_artifact(tmp_path, "salmon", "v2", mae=3.8)
    promote_model.promote(registry_path, first, operator="test")
    promote_model.promote(registry_path, second, operator="test")

    registry = promote_model.rollback(registry_path, "salmon", operator="test")

    entry = registry["commodities"]["salmon"]
    assert entry["current_champion"]["model_version"] == "cold-chain-rul-salmon:v1"
    assert any(
        challenger["model_version"] == "cold-chain-rul-salmon:v2"
        for challenger in entry["available_challengers"]
    )
    assert entry["promotion_history"][-1]["action"] == "rollback"


def test_invalid_artifact_fails_validation(tmp_path: Path) -> None:
    invalid = tmp_path / "invalid.json"
    invalid.write_text(json.dumps({"artifact_type": "linear_baseline_scaffold"}), encoding="utf-8")

    with pytest.raises(promote_model.PromotionError, match="missing artifact metadata"):
        promote_model.load_artifact_metadata(invalid)


def test_metadata_validation_requires_training_metrics(tmp_path: Path) -> None:
    artifact = write_artifact(tmp_path, "mango", "v1", mae=5.0)
    payload = json.loads(artifact.read_text(encoding="utf-8"))
    payload.pop("training_metrics")
    artifact.write_text(json.dumps(payload), encoding="utf-8")

    with pytest.raises(promote_model.PromotionError, match="training_metrics"):
        promote_model.load_artifact_metadata(artifact)


def test_cli_validate_and_promote(tmp_path: Path) -> None:
    artifact = write_artifact(tmp_path, "mango", "v1", mae=5.0)
    registry_path = tmp_path / "registry.json"

    assert promote_model.main(["validate", "--artifact", str(artifact)]) == 0
    assert promote_model.main([
        "promote",
        "--registry",
        str(registry_path),
        "--artifact",
        str(artifact),
    ]) == 0
    assert registry_path.exists()


def write_artifact(tmp_path: Path, commodity: str, version: str, mae: float) -> Path:
    payload = {
        "artifact_type": "linear_baseline_scaffold",
        "artifact_version": "baseline-json/v1",
        "model_version": f"cold-chain-rul-{commodity}:{version}",
        "model_name": f"cold-chain-rul-{commodity}",
        "commodity": commodity,
        "training_timestamp": "2026-06-30T12:00:00Z",
        "data_contract_version": "rul-training/v1",
        "training_metrics": {
            "mae_hours": mae,
            "baseline_mae_hours": mae + 1.0,
            "row_count": 4,
        },
        "coefficients": {"time_in_transit_hours": -1.0},
        "intercept": 100.0,
    }
    path = tmp_path / f"{commodity}_{version}.json"
    path.write_text(json.dumps(payload), encoding="utf-8")
    return path

from __future__ import annotations

import json
import logging
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from rul_service.domain.models import FeatureVector
from rul_service.domain.ports import ModelPort

LOGGER = logging.getLogger(__name__)


class ModelArtifactError(ValueError):
    pass


@dataclass(frozen=True)
class BaselineModelArtifact:
    commodity: str
    model_name: str
    artifact_version: str
    intercept: float
    coefficients: dict[str, float]

    @property
    def model_version(self) -> str:
        return f"{self.model_name}:{self.artifact_version}"

    def predict_hours(self, features: FeatureVector) -> float:
        value = self.intercept
        for column, coefficient in self.coefficients.items():
            value += coefficient * feature_value(features, column)
        return max(0.0, value)

    def status(self) -> dict[str, str]:
        return {
            "commodity": self.commodity,
            "model_name": self.model_name,
            "model_version": self.model_version,
            "artifact_version": self.artifact_version,
        }


class LocalBaselineArtifactLoader:
    def __init__(self, artifact_dir: Path) -> None:
        self._artifact_dir = artifact_dir

    def load(self, commodity_class: str) -> BaselineModelArtifact | None:
        commodity = normalize_commodity(commodity_class)
        result = self.load_with_status(commodity)
        if result.model is not None:
            return result.model
        LOGGER.info("RUL model fallback commodity=%s reason=%s", commodity, result.reason)
        return None

    def load_with_status(self, commodity_class: str) -> ModelLoadResult:
        commodity = normalize_commodity(commodity_class)
        artifact_path = self.artifact_path(commodity)
        if not artifact_path.exists():
            return ModelLoadResult(commodity=commodity, model=None, reason="artifact_missing")
        try:
            artifact = parse_artifact(json.loads(artifact_path.read_text(encoding="utf-8")))
        except (OSError, json.JSONDecodeError, ModelArtifactError) as exc:
            LOGGER.debug("Invalid RUL artifact details for commodity=%s: %s", commodity, exc)
            return ModelLoadResult(commodity=commodity, model=None, reason="artifact_invalid")

        if normalize_commodity(artifact.commodity) != commodity:
            return ModelLoadResult(commodity=commodity, model=None, reason="artifact_commodity_mismatch")

        LOGGER.info(
            "Loaded RUL model commodity=%s artifact_version=%s",
            commodity,
            artifact.artifact_version,
        )
        return ModelLoadResult(commodity=commodity, model=artifact, reason=None)

    def artifact_path(self, commodity: str) -> Path:
        return self._artifact_dir / f"{commodity}_baseline_model.json"

    def artifact_dir_configured(self) -> bool:
        return True

    def artifact_dir_exists(self) -> bool:
        return self._artifact_dir.exists()


@dataclass(frozen=True)
class ModelLoadResult:
    commodity: str
    model: BaselineModelArtifact | None
    reason: str | None


@dataclass(frozen=True)
class ModelRuntimeConfig:
    model_loading_enabled: bool
    artifact_path_configured: bool
    artifact_path_exists: bool
    deterministic_fallback_enabled: bool
    registry_metadata_configured: bool
    registry_metadata_summary: dict[str, Any] | None


class StaticModelStatusProvider:
    def __init__(self, status: dict[str, Any]) -> None:
        self._status = status

    def model_health_status(self) -> dict[str, Any]:
        return self._status


class DisabledModelStatusProvider(StaticModelStatusProvider):
    def __init__(self, registry_metadata_summary: dict[str, Any] | None = None) -> None:
        super().__init__({
            "model_loading_enabled": False,
            "artifact_path": {
                "configured": False,
                "exists": False,
            },
            "loaded_commodities": [],
            "failed_commodity_loads": [],
            "deterministic_fallback": {
                "enabled": True,
                "active": True,
                "reason": "model_loading_disabled",
            },
            "registry_metadata": registry_metadata_summary,
        })


class MissingArtifactPathStatusProvider(StaticModelStatusProvider):
    def __init__(self, registry_metadata_summary: dict[str, Any] | None = None) -> None:
        super().__init__({
            "model_loading_enabled": True,
            "artifact_path": {
                "configured": False,
                "exists": False,
            },
            "loaded_commodities": [],
            "failed_commodity_loads": [
                {"commodity": "*", "reason": "model_artifact_path_not_configured"}
            ],
            "deterministic_fallback": {
                "enabled": True,
                "active": True,
                "reason": "model_artifact_path_not_configured",
            },
            "registry_metadata": registry_metadata_summary,
        })


class ArtifactBackedModelRouter(ModelPort):
    def __init__(self,
                 loader: LocalBaselineArtifactLoader,
                 fallback: ModelPort,
                 registry_metadata_summary: dict[str, Any] | None = None) -> None:
        self._loader = loader
        self._fallback = fallback
        self._cache: dict[str, BaselineModelArtifact | None] = {}
        self._failures: dict[str, str] = {}
        self._registry_metadata_summary = registry_metadata_summary

    @property
    def model_version(self) -> str:
        return "artifact-router:fallback-enabled"

    def predict_hours(self, features: FeatureVector) -> float:
        commodity = normalize_commodity(features.commodity_class)
        if commodity not in self._cache:
            result = self._loader.load_with_status(commodity)
            self._cache[commodity] = result.model
            if result.reason is not None:
                self._failures[commodity] = result.reason
        model = self._cache[commodity]
        if model is None:
            reason = self._failures.get(commodity, "artifact_unavailable")
            LOGGER.info("RUL model fallback commodity=%s reason=%s", commodity, reason)
            return self._fallback.predict_hours(features)
        return model.predict_hours(features)

    def model_health_status(self) -> dict[str, Any]:
        loaded = [
            model.status()
            for model in self._cache.values()
            if model is not None
        ]
        failures = [
            {"commodity": commodity, "reason": reason}
            for commodity, reason in sorted(self._failures.items())
        ]
        return {
            "model_loading_enabled": True,
            "artifact_path": {
                "configured": self._loader.artifact_dir_configured(),
                "exists": self._loader.artifact_dir_exists(),
            },
            "loaded_commodities": loaded,
            "failed_commodity_loads": failures,
            "deterministic_fallback": {
                "enabled": True,
                "active": bool(failures) or not loaded,
                "reason": "artifact_unavailable" if failures else None,
            },
            "registry_metadata": self._registry_metadata_summary,
        }


def parse_artifact(payload: dict[str, Any]) -> BaselineModelArtifact:
    if payload.get("artifact_type") != "linear_baseline_scaffold":
        raise ModelArtifactError("artifact_type must be linear_baseline_scaffold")
    coefficients = payload.get("coefficients")
    if not isinstance(coefficients, dict) or not coefficients:
        raise ModelArtifactError("coefficients must be a non-empty object")
    return BaselineModelArtifact(
        commodity=required_string(payload, "commodity"),
        model_name=required_string(payload, "model_name"),
        artifact_version=artifact_version(payload),
        intercept=float(payload["intercept"]),
        coefficients={str(key): float(value) for key, value in coefficients.items()},
    )


def required_string(payload: dict[str, Any], key: str) -> str:
    value = payload.get(key)
    if not isinstance(value, str) or not value.strip():
        raise ModelArtifactError(f"{key} is required")
    return value


def artifact_version(payload: dict[str, Any]) -> str:
    value = payload.get("artifact_version") or payload.get("data_contract_version")
    if not isinstance(value, str) or not value.strip():
        raise ModelArtifactError("artifact_version is required")
    return value


def normalize_commodity(value: str) -> str:
    return value.strip().lower().replace("_", "-")


def feature_value(features: FeatureVector, column: str) -> float:
    values = {
        "rolling_temp_mean_c": features.rolling_temp_mean_c,
        "rolling_temp_variance": features.rolling_temp_variance,
        "time_above_limit_hours": features.degree_hours,
        "excursion_count": float(features.excursion_count),
        "excursion_magnitude_c": features.excursion_magnitude_c,
        "humidity_deviation": features.humidity_deviation,
        "door_open_count": float(features.door_open_count),
        "time_in_transit_hours": features.time_in_transit_hours,
        "degree_hours": features.degree_hours,
        "thermal_dose": features.thermal_dose,
    }
    return float(values.get(column, 0.0))

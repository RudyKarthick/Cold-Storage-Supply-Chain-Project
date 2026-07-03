from __future__ import annotations

import re
from datetime import datetime, timezone
from typing import Any

from pydantic import BaseModel, ConfigDict, Field, model_validator

from rul_service.domain.models import FeatureVector, RulPrediction


class FeatureVectorIn(BaseModel):
    model_config = ConfigDict(extra="ignore")

    batch_id: str = Field(min_length=1)
    container_id: str = Field(min_length=1)
    commodity_class: str = Field(default="salmon", min_length=1)
    rolling_temp_mean_c: float
    rolling_temp_variance: float = Field(ge=0)
    excursion_count: int = Field(ge=0)
    excursion_magnitude_c: float = Field(ge=0)
    degree_hours: float = Field(ge=0)
    thermal_dose: float = Field(ge=0)
    humidity_deviation: float
    door_open_count: int = Field(ge=0)
    time_in_transit_hours: float = Field(ge=0)
    feature_timestamp: str | None = None

    @model_validator(mode="before")
    @classmethod
    def accept_feature_service_payload(cls, data: Any) -> Any:
        if not isinstance(data, dict):
            return data

        normalized = dict(data)
        aliases = {
            "batchId": "batch_id",
            "containerId": "container_id",
            "rollingTemperatureMean": "rolling_temp_mean_c",
            "rollingTemperatureVariance": "rolling_temp_variance",
            "excursionCount": "excursion_count",
            "excursionMagnitudeCelsius": "excursion_magnitude_c",
            "cumulativeDegreeHours": "degree_hours",
            "humidityDeviation": "humidity_deviation",
            "doorOpenEvents": "door_open_count",
            "asOf": "feature_timestamp",
        }
        for source, target in aliases.items():
            if source in normalized and target not in normalized:
                normalized[target] = normalized[source]

        if "thermal_dose" not in normalized and "degree_hours" in normalized:
            normalized["thermal_dose"] = normalized["degree_hours"]

        if isinstance(normalized.get("feature_timestamp"), (int, float)):
            normalized["feature_timestamp"] = datetime.fromtimestamp(
                float(normalized["feature_timestamp"]),
                tz=timezone.utc,
            ).isoformat().replace("+00:00", "Z")

        if "time_in_transit_hours" not in normalized and "timeInTransit" in normalized:
            normalized["time_in_transit_hours"] = cls._duration_to_hours(normalized["timeInTransit"])

        return normalized

    @staticmethod
    def _duration_to_hours(value: Any) -> float:
        if isinstance(value, (int, float)):
            return float(value)
        if isinstance(value, str):
            match = re.fullmatch(
                r"PT(?:(?P<hours>\d+(?:\.\d+)?)H)?(?:(?P<minutes>\d+(?:\.\d+)?)M)?(?:(?P<seconds>\d+(?:\.\d+)?)S)?",
                value,
            )
            if match:
                hours = float(match.group("hours") or 0.0)
                minutes = float(match.group("minutes") or 0.0)
                seconds = float(match.group("seconds") or 0.0)
                return hours + minutes / 60.0 + seconds / 3600.0
        return 0.0

    def to_domain(self) -> FeatureVector:
        return FeatureVector(
            batch_id=self.batch_id,
            container_id=self.container_id,
            commodity_class=self.commodity_class,
            rolling_temp_mean_c=self.rolling_temp_mean_c,
            rolling_temp_variance=self.rolling_temp_variance,
            excursion_count=self.excursion_count,
            excursion_magnitude_c=self.excursion_magnitude_c,
            degree_hours=self.degree_hours,
            thermal_dose=self.thermal_dose,
            humidity_deviation=self.humidity_deviation,
            door_open_count=self.door_open_count,
            time_in_transit_hours=self.time_in_transit_hours,
            feature_timestamp=self.feature_timestamp,
        )


class RulPredictionOut(BaseModel):
    batch_id: str
    container_id: str
    commodity_class: str
    point_estimate_hours: float
    lower_bound_hours: float
    upper_bound_hours: float
    confidence: float
    model_version: str
    feature_snapshot: dict[str, Any]
    low_confidence_reason: str | None = None
    flags: tuple[str, ...]
    explanation: dict[str, Any] | None = None

    @classmethod
    def from_domain(cls, prediction: RulPrediction) -> RulPredictionOut:
        return cls(
            batch_id=prediction.batch_id,
            container_id=prediction.container_id,
            commodity_class=prediction.commodity_class,
            point_estimate_hours=prediction.point_estimate_hours,
            lower_bound_hours=prediction.lower_bound_hours,
            upper_bound_hours=prediction.upper_bound_hours,
            confidence=prediction.confidence,
            model_version=prediction.model_version,
            feature_snapshot=dict(prediction.feature_snapshot),
            low_confidence_reason=prediction.low_confidence_reason,
            flags=prediction.flags,
            explanation=dict(prediction.explanation) if prediction.explanation else None,
        )


class V3PredictionInferIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    features: dict[str, float] = Field(default_factory=dict)
    time_horizon_hours: float | None = Field(default=None, ge=0)

from __future__ import annotations

from typing import Protocol

from rul_service.domain.models import FeatureVector, RulPrediction


class ModelPort(Protocol):
    @property
    def model_version(self) -> str:
        """Version used for audit lineage."""

    def predict_hours(self, features: FeatureVector) -> float:
        """Return a point RUL estimate in hours."""


class PredictionPublisher(Protocol):
    def publish(self, prediction: RulPrediction) -> None:
        """Publish an RUL prediction."""

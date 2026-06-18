from __future__ import annotations

from typing import Any, Protocol, cast

import numpy as np

from rul_service.domain.models import FeatureVector
from rul_service.domain.ports import ModelPort


class _OnnxInput(Protocol):
    name: str


class _OnnxSession(Protocol):
    def get_inputs(self) -> list[_OnnxInput]: ...

    def run(self, output_names: Any, input_feed: dict[str, np.ndarray]) -> list[np.ndarray]: ...


class OnnxModelAdapter(ModelPort):
    def __init__(self, model_path: str, *, model_version: str) -> None:
        self._model_path = model_path
        self._model_version = model_version
        self._session: _OnnxSession | None = None

    @property
    def model_version(self) -> str:
        return self._model_version

    def predict_hours(self, features: FeatureVector) -> float:
        session = self._load_session()
        input_name = session.get_inputs()[0].name
        output = session.run(None, {input_name: self._to_array(features)})[0]
        return float(output[0][0])

    def _load_session(self) -> _OnnxSession:
        if self._session is None:
            import onnxruntime as ort

            self._session = cast(
                _OnnxSession,
                ort.InferenceSession(
                    self._model_path,
                    providers=["CPUExecutionProvider"],
                ),
            )
        return self._session

    def _to_array(self, features: FeatureVector) -> np.ndarray:
        return np.array(
            [
                [
                    features.rolling_temp_mean_c,
                    features.rolling_temp_variance,
                    float(features.excursion_count),
                    features.excursion_magnitude_c,
                    features.degree_hours,
                    features.thermal_dose,
                    features.humidity_deviation,
                    float(features.door_open_count),
                    features.time_in_transit_hours,
                ]
            ],
            dtype=np.float32,
        )

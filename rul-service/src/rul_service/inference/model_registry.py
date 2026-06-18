from __future__ import annotations

from dataclasses import dataclass

from rul_service.config import Settings
from rul_service.inference.onnx_adapter import OnnxModelAdapter


@dataclass(frozen=True)
class ModelRegistry:
    settings: Settings

    def load_champion(self, commodity_class: str) -> OnnxModelAdapter:
        import mlflow

        mlflow.set_tracking_uri(self.settings.mlflow_tracking_uri)
        model_uri = f"models:/{commodity_class}-rul/{self.settings.model_stage}"
        local_path = mlflow.artifacts.download_artifacts(model_uri)
        return OnnxModelAdapter(local_path, model_version=model_uri)

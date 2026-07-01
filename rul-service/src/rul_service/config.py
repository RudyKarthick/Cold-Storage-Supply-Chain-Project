from __future__ import annotations

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="RUL_", env_file=".env", extra="ignore")

    kafka_bootstrap_servers: str = "localhost:9092"
    kafka_features_topic: str = "reefer.features"
    kafka_predictions_topic: str = "reefer.rul.predictions"
    kafka_group_id: str = "rul-service"
    mlflow_tracking_uri: str = "http://localhost:5000"
    model_stage: str = "champion"
    onnx_model_path: str | None = None
    enable_model_loading: bool = False
    model_artifact_path: str | None = None
    model_registry_metadata_path: str | None = None
    consumer_enabled: bool = False
    min_history_hours: float = Field(default=1.0, ge=0)


def get_settings() -> Settings:
    return Settings()

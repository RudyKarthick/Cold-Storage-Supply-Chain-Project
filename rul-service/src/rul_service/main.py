from __future__ import annotations

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI

from rul_service.api.routes import router
from rul_service.config import get_settings
from rul_service.domain.irreversibility import IrreversibilityGuard
from rul_service.domain.models import FeatureVector
from rul_service.domain.ports import ModelPort
from rul_service.domain.rul_calculator import RulCalculator
from rul_service.inference.baseline_artifact_loader import (
    ArtifactBackedModelRouter,
    DisabledModelStatusProvider,
    LocalBaselineArtifactLoader,
    MissingArtifactPathStatusProvider,
)
from rul_service.inference.v3_prediction_artifact_status import (
    DisabledV3PredictionStatusProvider,
    V3PredictionArtifactStatusProvider,
)
from rul_service.messaging.consumer import FeatureConsumer
from rul_service.messaging.producer import KafkaPredictionPublisher
from rul_service.observability import configure_logging

from pathlib import Path
import logging
import json

LOGGER = logging.getLogger(__name__)


class ConservativeRuntimeModel:
    model_version = "runtime-rule-model:unconfigured"

    def predict_hours(self, features: FeatureVector) -> float:
        damage = (
            features.thermal_dose * 5.0
            + features.degree_hours * 2.5
            + features.excursion_magnitude_c * 3.0
            + features.door_open_count * 1.0
            + abs(features.humidity_deviation) * 0.2
        )
        return max(0.0, 240.0 - features.time_in_transit_hours - damage)


def runtime_model_from_settings(settings: object) -> ModelPort:
    fallback: ModelPort = ConservativeRuntimeModel()
    enable_model_loading = bool(getattr(settings, "enable_model_loading", False))
    artifact_path = getattr(settings, "model_artifact_path", None)
    registry_metadata_summary = registry_summary(getattr(settings, "model_registry_metadata_path", None))
    if not enable_model_loading:
        LOGGER.info("RUL model loading disabled; using deterministic runtime fallback")
        return fallback
    if not artifact_path:
        LOGGER.warning("RUL model fallback reason=model_artifact_path_not_configured")
        return fallback
    LOGGER.info("RUL model loading enabled; local artifact lookup active")
    return ArtifactBackedModelRouter(
        LocalBaselineArtifactLoader(Path(str(artifact_path))),
        fallback,
        registry_metadata_summary=registry_metadata_summary,
    )


def model_status_provider_from_settings(settings: object, model: ModelPort) -> object:
    if hasattr(model, "model_health_status"):
        return model
    registry_metadata_summary = registry_summary(getattr(settings, "model_registry_metadata_path", None))
    if bool(getattr(settings, "enable_model_loading", False)) and not getattr(settings, "model_artifact_path", None):
        return MissingArtifactPathStatusProvider(registry_metadata_summary)
    return DisabledModelStatusProvider(registry_metadata_summary)


def v3_prediction_status_provider_from_settings(settings: object) -> object:
    if not bool(getattr(settings, "v3_prediction_enable", False)):
        LOGGER.info("V3 prediction scaffold disabled")
        return DisabledV3PredictionStatusProvider()
    artifact_path = getattr(settings, "v3_prediction_artifact_path", None)
    if not artifact_path:
        LOGGER.warning("V3 prediction scaffold inactive reason=artifact_path_not_configured")
        return V3PredictionArtifactStatusProvider(None)
    LOGGER.info("V3 prediction scaffold enabled; loading artifact metadata")
    return V3PredictionArtifactStatusProvider(Path(str(artifact_path)))


def registry_summary(registry_path: object) -> dict[str, object] | None:
    if not registry_path:
        return None
    path = Path(str(registry_path))
    if not path.exists():
        return {"configured": True, "available": False}
    try:
        registry = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {"configured": True, "available": False, "error": "invalid_registry_metadata"}
    commodities = registry.get("commodities", {})
    if not isinstance(commodities, dict):
        return {"configured": True, "available": False, "error": "invalid_registry_metadata"}
    return {
        "configured": True,
        "available": True,
        "schema_version": registry.get("schema_version"),
        "commodities": [
            {
                "commodity": commodity,
                "current_champion": champion_summary(entry.get("current_champion")),
                "challenger_count": len(entry.get("available_challengers", [])),
                "promotion_history_count": len(entry.get("promotion_history", [])),
            }
            for commodity, entry in sorted(commodities.items())
            if isinstance(entry, dict)
        ],
    }


def champion_summary(champion: object) -> dict[str, object] | None:
    if not isinstance(champion, dict):
        return None
    return {
        "model_version": champion.get("model_version"),
        "artifact_version": champion.get("artifact_version"),
        "training_timestamp": champion.get("training_timestamp"),
    }


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    configure_logging()
    settings = get_settings()
    model = runtime_model_from_settings(settings)
    app.state.rul_calculator = RulCalculator(model, IrreversibilityGuard())
    app.state.model_status_provider = model_status_provider_from_settings(settings, model)
    app.state.v3_prediction_status_provider = v3_prediction_status_provider_from_settings(settings)
    app.state.kafka_consumer = None

    if settings.consumer_enabled:
        publisher = KafkaPredictionPublisher(settings)
        consumer = FeatureConsumer(settings, app.state.rul_calculator, publisher)
        consumer.start()
        app.state.kafka_consumer = consumer

    try:
        yield
    finally:
        if app.state.kafka_consumer is not None:
            app.state.kafka_consumer.stop()


app = FastAPI(title="rul-service", version="0.1.0", lifespan=lifespan)
app.include_router(router)

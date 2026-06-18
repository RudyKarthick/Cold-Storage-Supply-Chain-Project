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
from rul_service.messaging.consumer import FeatureConsumer
from rul_service.messaging.producer import KafkaPredictionPublisher
from rul_service.observability import configure_logging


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


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    configure_logging()
    settings = get_settings()
    model: ModelPort = ConservativeRuntimeModel()
    app.state.rul_calculator = RulCalculator(model, IrreversibilityGuard())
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

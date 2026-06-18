from __future__ import annotations

import json
from typing import Any

from rul_service.api.schemas import RulPredictionOut
from rul_service.config import Settings
from rul_service.domain.models import RulPrediction
from rul_service.domain.ports import PredictionPublisher


class KafkaPredictionPublisher(PredictionPublisher):
    def __init__(self, settings: Settings) -> None:
        from confluent_kafka import Producer

        self._topic = settings.kafka_predictions_topic
        self._producer = Producer({"bootstrap.servers": settings.kafka_bootstrap_servers})

    def publish(self, prediction: RulPrediction) -> None:
        payload: dict[str, Any] = RulPredictionOut.from_domain(prediction).model_dump(mode="json")
        payload = {
            "containerId": payload["container_id"],
            "batchId": payload["batch_id"],
            "pointEstimateHours": payload["point_estimate_hours"],
            "lowerBoundHours": payload["lower_bound_hours"],
            "upperBoundHours": payload["upper_bound_hours"],
            "confidence": payload["confidence"],
            "modelVersion": payload["model_version"],
            "featureSnapshot": payload["feature_snapshot"],
            "commodityClass": payload["commodity_class"],
            "lowConfidenceReason": payload["low_confidence_reason"],
            "flags": payload["flags"],
        }
        self._producer.produce(
            self._topic,
            key=prediction.batch_id,
            value=json.dumps(payload).encode("utf-8"),
        )
        self._producer.flush(5.0)

from __future__ import annotations

import json
import threading

from rul_service.api.schemas import FeatureVectorIn
from rul_service.config import Settings
from rul_service.domain.ports import PredictionPublisher
from rul_service.domain.rul_calculator import RulCalculator


class FeatureConsumer:
    def __init__(
        self,
        settings: Settings,
        calculator: RulCalculator,
        publisher: PredictionPublisher,
    ) -> None:
        from confluent_kafka import Consumer

        self._settings = settings
        self._calculator = calculator
        self._publisher = publisher
        self._consumer = Consumer(
            {
                "bootstrap.servers": settings.kafka_bootstrap_servers,
                "group.id": settings.kafka_group_id,
                "auto.offset.reset": "earliest",
                "enable.auto.commit": False,
            }
        )
        self._stop_event = threading.Event()
        self._thread: threading.Thread | None = None

    def start(self) -> None:
        self._consumer.subscribe([self._settings.kafka_features_topic])
        self._thread = threading.Thread(target=self._run, name="rul-feature-consumer", daemon=True)
        self._thread.start()

    def stop(self) -> None:
        self._stop_event.set()
        if self._thread is not None:
            self._thread.join(timeout=5)
        self._consumer.close()

    def _run(self) -> None:
        while not self._stop_event.is_set():
            message = self._consumer.poll(1.0)
            if message is None or message.error():
                continue
            value = message.value()
            if value is None:
                continue
            payload = FeatureVectorIn.model_validate(json.loads(value.decode("utf-8")))
            prediction = self._calculator.predict(payload.to_domain())
            self._publisher.publish(prediction)
            self._consumer.commit(message=message, asynchronous=False)

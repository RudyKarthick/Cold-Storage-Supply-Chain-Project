from __future__ import annotations

import logging

from prometheus_client import Counter, Histogram

PREDICTIONS_TOTAL = Counter("rul_predictions_total", "Total RUL predictions emitted")
INFERENCE_LATENCY_SECONDS = Histogram("rul_inference_latency_seconds", "RUL inference latency")


def configure_logging() -> None:
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)s %(name)s %(message)s",
    )

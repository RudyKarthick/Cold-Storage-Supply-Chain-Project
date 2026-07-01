from __future__ import annotations

import argparse
import json
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


REGISTRY_SCHEMA_VERSION = "rul-local-model-registry/v1"
REQUIRED_ARTIFACT_FIELDS = (
    "artifact_type",
    "artifact_version",
    "model_version",
    "model_name",
    "commodity",
    "training_timestamp",
    "data_contract_version",
    "training_metrics",
    "coefficients",
    "intercept",
)


class PromotionError(ValueError):
    pass


@dataclass(frozen=True)
class ArtifactMetadata:
    model_version: str
    model_name: str
    commodity: str
    training_timestamp: str
    data_contract_version: str
    artifact_version: str
    training_metrics: dict[str, Any]
    artifact_path: str

    def to_dict(self) -> dict[str, Any]:
        return {
            "model_version": self.model_version,
            "model_name": self.model_name,
            "commodity": self.commodity,
            "training_timestamp": self.training_timestamp,
            "data_contract_version": self.data_contract_version,
            "artifact_version": self.artifact_version,
            "training_metrics": self.training_metrics,
            "artifact_path": self.artifact_path,
        }


def load_artifact_metadata(path: Path) -> ArtifactMetadata:
    try:
        payload = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise PromotionError(f"invalid artifact JSON: {exc}") from exc
    if not isinstance(payload, dict):
        raise PromotionError("artifact must be a JSON object")
    validate_artifact_payload(payload)
    return ArtifactMetadata(
        model_version=payload["model_version"],
        model_name=payload["model_name"],
        commodity=normalize_commodity(payload["commodity"]),
        training_timestamp=payload["training_timestamp"],
        data_contract_version=payload["data_contract_version"],
        artifact_version=payload["artifact_version"],
        training_metrics=payload["training_metrics"],
        artifact_path=str(path),
    )


def validate_artifact_payload(payload: dict[str, Any]) -> None:
    missing = [field for field in REQUIRED_ARTIFACT_FIELDS if field not in payload]
    if missing:
        raise PromotionError(f"missing artifact metadata: {', '.join(missing)}")
    if payload["artifact_type"] != "linear_baseline_scaffold":
        raise PromotionError("artifact_type must be linear_baseline_scaffold")
    for field in ("artifact_version", "model_version", "model_name", "commodity", "training_timestamp", "data_contract_version"):
        if not isinstance(payload[field], str) or not payload[field].strip():
            raise PromotionError(f"{field} must be a non-empty string")
    if not isinstance(payload["training_metrics"], dict) or "mae_hours" not in payload["training_metrics"]:
        raise PromotionError("training_metrics must include mae_hours")
    if not isinstance(payload["coefficients"], dict) or not payload["coefficients"]:
        raise PromotionError("coefficients must be a non-empty object")
    try:
        float(payload["intercept"])
    except (TypeError, ValueError) as exc:
        raise PromotionError("intercept must be numeric") from exc


def load_registry(path: Path) -> dict[str, Any]:
    if not path.exists():
        return {"schema_version": REGISTRY_SCHEMA_VERSION, "commodities": {}}
    try:
        registry = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise PromotionError(f"invalid registry JSON: {exc}") from exc
    if registry.get("schema_version") != REGISTRY_SCHEMA_VERSION:
        raise PromotionError(f"registry schema_version must be {REGISTRY_SCHEMA_VERSION}")
    if not isinstance(registry.get("commodities"), dict):
        raise PromotionError("registry.commodities must be an object")
    return registry


def save_registry(path: Path, registry: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(registry, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def promote(registry_path: Path, artifact_path: Path, operator: str = "local") -> dict[str, Any]:
    metadata = load_artifact_metadata(artifact_path)
    registry = load_registry(registry_path)
    entry = commodity_entry(registry, metadata.commodity)
    previous = entry.get("current_champion")
    entry["current_champion"] = metadata.to_dict()
    entry["available_challengers"] = without_version(entry["available_challengers"], metadata.model_version)
    if previous is not None and previous.get("model_version") != metadata.model_version:
        entry["available_challengers"] = upsert_metadata(entry["available_challengers"], previous)
    entry["promotion_history"].append(history_event("promote", operator, previous, metadata.to_dict()))
    save_registry(registry_path, registry)
    return registry


def rollback(registry_path: Path, commodity: str, operator: str = "local") -> dict[str, Any]:
    registry = load_registry(registry_path)
    normalized = normalize_commodity(commodity)
    entry = commodity_entry(registry, normalized)
    current = entry.get("current_champion")
    previous = previous_champion_from_history(entry)
    if previous is None:
        raise PromotionError(f"no previous champion recorded for {normalized}")
    entry["current_champion"] = previous
    entry["available_challengers"] = without_version(entry["available_challengers"], previous["model_version"])
    if current is not None:
        entry["available_challengers"] = upsert_metadata(entry["available_challengers"], current)
    entry["promotion_history"].append(history_event("rollback", operator, current, previous))
    save_registry(registry_path, registry)
    return registry


def commodity_entry(registry: dict[str, Any], commodity: str) -> dict[str, Any]:
    commodities = registry["commodities"]
    if commodity not in commodities:
        commodities[commodity] = {
            "current_champion": None,
            "available_challengers": [],
            "promotion_history": [],
        }
    entry = commodities[commodity]
    entry.setdefault("current_champion", None)
    entry.setdefault("available_challengers", [])
    entry.setdefault("promotion_history", [])
    return entry


def previous_champion_from_history(entry: dict[str, Any]) -> dict[str, Any] | None:
    for event in reversed(entry["promotion_history"]):
        previous = event.get("previous_champion")
        if previous is not None:
            return previous
    return None


def history_event(action: str,
                  operator: str,
                  previous: dict[str, Any] | None,
                  selected: dict[str, Any]) -> dict[str, Any]:
    return {
        "action": action,
        "operator": operator,
        "at": now_utc(),
        "previous_champion": previous,
        "selected_model": selected,
    }


def upsert_metadata(items: list[dict[str, Any]], metadata: dict[str, Any]) -> list[dict[str, Any]]:
    return without_version(items, metadata["model_version"]) + [metadata]


def without_version(items: list[dict[str, Any]], model_version: str) -> list[dict[str, Any]]:
    return [item for item in items if item.get("model_version") != model_version]


def normalize_commodity(value: str) -> str:
    return value.strip().lower().replace("_", "-")


def now_utc() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Maintain local RUL model promotion metadata.")
    subparsers = parser.add_subparsers(dest="command", required=True)

    validate_parser = subparsers.add_parser("validate", help="Validate artifact compatibility")
    validate_parser.add_argument("--artifact", type=Path, required=True)

    promote_parser = subparsers.add_parser("promote", help="Promote an artifact in the local registry")
    promote_parser.add_argument("--registry", type=Path, required=True)
    promote_parser.add_argument("--artifact", type=Path, required=True)
    promote_parser.add_argument("--operator", default="local")

    rollback_parser = subparsers.add_parser("rollback", help="Rollback to the previous champion")
    rollback_parser.add_argument("--registry", type=Path, required=True)
    rollback_parser.add_argument("--commodity", required=True)
    rollback_parser.add_argument("--operator", default="local")

    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        if args.command == "validate":
            metadata = load_artifact_metadata(args.artifact)
            print(json.dumps({"valid": True, "artifact": metadata.to_dict()}, indent=2))
            return 0
        if args.command == "promote":
            registry = promote(args.registry, args.artifact, args.operator)
            print(json.dumps(registry, indent=2, sort_keys=True))
            return 0
        if args.command == "rollback":
            registry = rollback(args.registry, args.commodity, args.operator)
            print(json.dumps(registry, indent=2, sort_keys=True))
            return 0
    except PromotionError as exc:
        print(f"ERROR {exc}")
        return 2
    return 2


if __name__ == "__main__":
    raise SystemExit(main())

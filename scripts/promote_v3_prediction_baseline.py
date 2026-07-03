#!/usr/bin/env python3
"""Maintain local promotion metadata for V3 baseline prediction artifacts.

This script updates a JSON registry only. It does not deploy, serve, or load
prediction artifacts into any runtime service.
"""

from __future__ import annotations

import argparse
import json
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from validate_v3_prediction_artifacts import validate_prediction_artifacts


REGISTRY_SCHEMA_VERSION = "v3-prediction-baseline-registry-1"
NON_PRODUCTION_NOTICE = "Synthetic fixture-backed reference artifacts only. Not approved for runtime serving."


class PromotionError(Exception):
    """Raised when local promotion metadata cannot be updated."""


def utc_now() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def load_json(path: Path) -> dict[str, Any]:
    return json.loads(path.read_text(encoding="utf-8"))


def artifact_descriptor(artifact_dir: Path) -> dict[str, Any]:
    artifact_dir = artifact_dir.resolve()
    errors = validate_prediction_artifacts(artifact_dir)
    if errors:
        formatted = "\n- ".join(errors)
        raise PromotionError(f"artifact validation failed:\n- {formatted}")
    model = load_json(artifact_dir / "baseline_model.json")
    metadata = model["metadata"]
    return {
        "artifactVersion": metadata["artifactVersion"],
        "artifactSchemaVersion": metadata["artifactSchemaVersion"],
        "artifactPath": str(artifact_dir),
        "fixtureBacked": True,
        "productionData": False,
        "modelType": "baseline",
        "trainingData": "synthetic",
        "runtimeServing": False,
        "generatedAt": metadata["generatedAt"],
        "nonProductionNotice": NON_PRODUCTION_NOTICE,
    }


def empty_registry() -> dict[str, Any]:
    return {
        "metadata": {
            "registrySchemaVersion": REGISTRY_SCHEMA_VERSION,
            "fixtureBacked": True,
            "productionData": False,
            "modelType": "baseline",
            "trainingData": "synthetic",
            "runtimeServing": False,
            "nonProductionNotice": NON_PRODUCTION_NOTICE,
        },
        "currentChampion": None,
        "challengers": [],
        "promotionHistory": [],
    }


def load_registry(path: Path) -> dict[str, Any]:
    if not path.exists():
        return empty_registry()
    registry = load_json(path)
    metadata = registry.get("metadata", {})
    if metadata.get("registrySchemaVersion") != REGISTRY_SCHEMA_VERSION:
        raise PromotionError(f"unsupported registrySchemaVersion: {metadata.get('registrySchemaVersion')}")
    return registry


def write_registry(path: Path, registry: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(registry, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def remove_matching_challenger(registry: dict[str, Any], artifact_version: str) -> None:
    registry["challengers"] = [
        challenger
        for challenger in registry.get("challengers", [])
        if challenger.get("artifactVersion") != artifact_version
    ]


def promote(registry_path: Path, artifact_dir: Path, operator: str) -> dict[str, Any]:
    registry = load_registry(registry_path)
    descriptor = artifact_descriptor(artifact_dir)
    now = utc_now()
    previous = registry.get("currentChampion")

    if previous and previous.get("artifactVersion") != descriptor["artifactVersion"]:
        remove_matching_challenger(registry, previous["artifactVersion"])
        registry.setdefault("challengers", []).append(previous)

    remove_matching_challenger(registry, descriptor["artifactVersion"])
    descriptor = {**descriptor, "promotedAt": now, "operator": operator}
    registry["currentChampion"] = descriptor
    registry.setdefault("promotionHistory", []).append(
        {
            "action": "promote",
            "timestamp": now,
            "operator": operator,
            "fromChampion": previous,
            "toChampion": descriptor,
            "nonProductionNotice": NON_PRODUCTION_NOTICE,
        }
    )
    write_registry(registry_path, registry)
    return registry


def rollback(registry_path: Path, operator: str, to_artifact_version: str | None = None) -> dict[str, Any]:
    registry = load_registry(registry_path)
    current = registry.get("currentChampion")
    if not current:
        raise PromotionError("cannot rollback without a current champion")

    candidate = None
    if to_artifact_version:
        for challenger in registry.get("challengers", []):
            if challenger.get("artifactVersion") == to_artifact_version:
                candidate = challenger
                break
    else:
        for event in reversed(registry.get("promotionHistory", [])):
            previous = event.get("fromChampion")
            if event.get("action") == "promote" and previous:
                candidate = previous
                break

    if not candidate:
        raise PromotionError("rollback target was not found in promotion metadata")

    now = utc_now()
    remove_matching_challenger(registry, candidate["artifactVersion"])
    remove_matching_challenger(registry, current["artifactVersion"])
    registry.setdefault("challengers", []).append(current)
    candidate = {**candidate, "promotedAt": now, "operator": operator}
    registry["currentChampion"] = candidate
    registry.setdefault("promotionHistory", []).append(
        {
            "action": "rollback",
            "timestamp": now,
            "operator": operator,
            "fromChampion": current,
            "toChampion": candidate,
            "nonProductionNotice": NON_PRODUCTION_NOTICE,
        }
    )
    write_registry(registry_path, registry)
    return registry


def cmd_validate(args: argparse.Namespace) -> int:
    errors = validate_prediction_artifacts(Path(args.artifact_dir))
    if errors:
        print("V3 prediction artifact validation failed:")
        for error in errors:
            print(f"- {error}")
        return 1
    print(f"V3 prediction artifact validation passed: {Path(args.artifact_dir)}")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate/promote V3 baseline prediction artifacts in local metadata.")
    subcommands = parser.add_subparsers(dest="command", required=True)

    validate_parser = subcommands.add_parser("validate", help="Validate an artifact directory.")
    validate_parser.add_argument("--artifact-dir", required=True)

    promote_parser = subcommands.add_parser("promote", help="Promote an artifact directory as the local champion.")
    promote_parser.add_argument("--registry", required=True)
    promote_parser.add_argument("--artifact-dir", required=True)
    promote_parser.add_argument("--operator", required=True)

    rollback_parser = subcommands.add_parser("rollback", help="Rollback local champion metadata.")
    rollback_parser.add_argument("--registry", required=True)
    rollback_parser.add_argument("--operator", required=True)
    rollback_parser.add_argument("--to-artifact-version")

    args = parser.parse_args()
    try:
        if args.command == "validate":
            return cmd_validate(args)
        if args.command == "promote":
            registry = promote(Path(args.registry), Path(args.artifact_dir), args.operator)
            print(f"Promoted V3 baseline champion: {registry['currentChampion']['artifactVersion']}")
            print(NON_PRODUCTION_NOTICE)
            return 0
        if args.command == "rollback":
            registry = rollback(Path(args.registry), args.operator, args.to_artifact_version)
            print(f"Rolled back V3 baseline champion: {registry['currentChampion']['artifactVersion']}")
            print(NON_PRODUCTION_NOTICE)
            return 0
    except PromotionError as exc:
        print(f"V3 prediction promotion failed: {exc}", file=sys.stderr)
        return 1
    return 1


if __name__ == "__main__":
    raise SystemExit(main())

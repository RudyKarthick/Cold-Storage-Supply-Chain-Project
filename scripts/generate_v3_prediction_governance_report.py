#!/usr/bin/env python3
"""Generate a local V3 prediction analytics/governance report.

This script reads synthetic baseline artifacts, optional local promotion
metadata, and Phase 3L evaluation outputs. It does not modify runtime services,
deploy models, or make production ML claims.
"""

from __future__ import annotations

import argparse
import csv
import json
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from validate_v3_prediction_artifacts import validate_prediction_artifacts


DEFAULT_OUTPUT_MD = Path("docs/V3_PREDICTION_GOVERNANCE_REPORT.md")
NON_PRODUCTION_STATEMENT = (
    "This report is not production-ready evidence. It uses synthetic fixture-backed "
    "reference artifacts and offline evaluation outputs only."
)
REQUIRED_EVALUATION_FILES = ("evaluation_report.json", "prediction_results.csv", "confusion_summary.json")


class GovernanceReportError(Exception):
    """Raised when a governance report cannot be generated."""


def utc_now() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def load_json(path: Path, label: str) -> dict[str, Any]:
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise GovernanceReportError(f"missing {label}: {path.name}") from exc
    except json.JSONDecodeError as exc:
        raise GovernanceReportError(f"{label} is invalid JSON: {path.name}: {exc}") from exc


def validate_artifact_dir(artifact_dir: Path) -> None:
    errors = validate_prediction_artifacts(artifact_dir)
    if errors:
        formatted = "\n- ".join(errors)
        raise GovernanceReportError(f"artifact validation failed before report generation:\n- {formatted}")


def validate_evaluation_dir(evaluation_dir: Path) -> None:
    missing = [file_name for file_name in REQUIRED_EVALUATION_FILES if not (evaluation_dir / file_name).exists()]
    if missing:
        raise GovernanceReportError(f"missing evaluation file(s): {', '.join(missing)}")


def read_prediction_result_count(path: Path) -> int:
    with path.open(newline="", encoding="utf-8") as handle:
        return sum(1 for _ in csv.DictReader(handle))


def load_registry_summary(registry_path: Path | None) -> dict[str, Any]:
    if registry_path is None:
        return {
            "status": "not_provided",
            "message": "No local promotion registry was provided.",
        }
    if not registry_path.exists():
        return {
            "status": "not_found",
            "path": str(registry_path),
            "message": "Promotion registry path was provided, but the file does not exist.",
        }
    registry = load_json(registry_path, "promotion registry")
    champion = registry.get("currentChampion")
    return {
        "status": "loaded",
        "path": str(registry_path),
        "metadata": registry.get("metadata", {}),
        "currentChampion": champion,
        "challengerCount": len(registry.get("challengers", []) or []),
        "promotionHistoryCount": len(registry.get("promotionHistory", []) or []),
    }


def bool_label(value: Any) -> str:
    if value is True:
        return "true"
    if value is False:
        return "false"
    if value is None:
        return "n/a"
    return str(value)


def metric_label(value: Any) -> str:
    if value is None:
        return "n/a"
    if isinstance(value, float):
        return f"{value:.6f}"
    return str(value)


def markdown_table(headers: list[str], rows: list[list[str]]) -> str:
    lines = [
        "| " + " | ".join(headers) + " |",
        "| " + " | ".join("---" for _ in headers) + " |",
    ]
    for row in rows:
        lines.append("| " + " | ".join(str(cell).replace("\n", " ") for cell in row) + " |")
    return "\n".join(lines)


def build_summary(artifact_dir: Path, evaluation_dir: Path, registry_path: Path | None) -> dict[str, Any]:
    artifact_dir = artifact_dir.resolve()
    evaluation_dir = evaluation_dir.resolve()
    validate_artifact_dir(artifact_dir)
    validate_evaluation_dir(evaluation_dir)

    model = load_json(artifact_dir / "baseline_model.json", "baseline model artifact")
    metrics_artifact = load_json(artifact_dir / "metrics.json", "metrics artifact")
    feature_summary = load_json(artifact_dir / "feature_summary.json", "feature summary artifact")
    evaluation_report = load_json(evaluation_dir / "evaluation_report.json", "evaluation report")
    confusion_summary = load_json(evaluation_dir / "confusion_summary.json", "confusion summary")
    result_count = read_prediction_result_count(evaluation_dir / "prediction_results.csv")
    registry_summary = load_registry_summary(registry_path)

    artifact_metadata = model.get("metadata", {})
    evaluation_metadata = evaluation_report.get("metadata", {})
    summary_metadata = {
        "reportGeneratedAt": utc_now(),
        "reportType": "v3_prediction_governance_report",
        "fixtureBacked": True,
        "productionData": False,
        "trainingData": "synthetic",
        "runtimeServing": False,
        "notProductionReady": True,
        "warning": NON_PRODUCTION_STATEMENT,
    }

    return {
        "metadata": summary_metadata,
        "artifactDir": str(artifact_dir),
        "evaluationDir": str(evaluation_dir),
        "artifactMetadata": artifact_metadata,
        "artifactMetrics": metrics_artifact.get("targets", {}),
        "featureSummary": {
            "rowCount": feature_summary.get("rowCount"),
            "featureCount": len(feature_summary.get("features", {}) or {}),
        },
        "evaluationMetadata": evaluation_metadata,
        "evaluationOverall": evaluation_report.get("overall", {}),
        "targetMetrics": evaluation_report.get("targetMetrics", {}),
        "confusionSummary": confusion_summary.get("targets", {}),
        "confusionOverall": confusion_summary.get("overall", {}),
        "predictionResultRows": result_count,
        "predictionTargets": sorted((model.get("targets", {}) or {}).keys()),
        "promotionRegistry": registry_summary,
        "knownLimitations": [
            "Synthetic fixture-backed data only; no real operational customer data is used.",
            "Baseline predictions use observed label rates, not a production ML model.",
            "Evaluation uses small reference fixtures and is not a production performance estimate.",
            "Promotion metadata is local JSON only and does not deploy or serve artifacts.",
            "Predictions are not integrated with risk, agent, telemetry, or decision workflows.",
        ],
        "recommendedNextActions": [
            "Add model-card style review gates before any production-serving claim.",
            "Compare champion and challenger artifacts with the same evaluation workflow.",
            "Expand replay scenarios and labels before considering operational pilots.",
            "Add calibration and drift checks once real historical data exists.",
            "Keep deterministic fallback and human approval boundaries intact.",
        ],
    }


def render_markdown(summary: dict[str, Any]) -> str:
    metadata = summary["metadata"]
    artifact_metadata = summary["artifactMetadata"]
    evaluation_overall = summary["evaluationOverall"]
    registry = summary["promotionRegistry"]

    target_rows = []
    for target in summary["predictionTargets"]:
        metrics = summary["targetMetrics"].get(target, {})
        confusion = summary["confusionSummary"].get(target, {})
        target_rows.append(
            [
                target,
                metric_label(metrics.get("accuracy")),
                metric_label(metrics.get("precision")),
                metric_label(metrics.get("recall")),
                metric_label(metrics.get("falsePositives")),
                metric_label(metrics.get("falseNegatives")),
                metric_label(metrics.get("targetCoverage")),
                metric_label(confusion.get("evaluatedRows")),
            ]
        )

    champion = registry.get("currentChampion") or {}
    promotion_rows = [
        ["Registry status", registry.get("status", "unknown")],
        ["Registry path", registry.get("path", "n/a")],
        ["Current champion", champion.get("artifactVersion", "none")],
        ["Champion operator", champion.get("operator", "n/a")],
        ["Challenger count", registry.get("challengerCount", "n/a")],
        ["Promotion history count", registry.get("promotionHistoryCount", "n/a")],
    ]

    lines = [
        "# V3 Prediction Governance Report",
        "",
        f"Generated at: `{metadata['reportGeneratedAt']}`",
        "",
        "## Production Readiness",
        "",
        f"**Not production-ready:** {NON_PRODUCTION_STATEMENT}",
        "",
        markdown_table(
            ["Boundary", "Value"],
            [
                ["fixtureBacked", bool_label(metadata.get("fixtureBacked"))],
                ["productionData", bool_label(metadata.get("productionData"))],
                ["trainingData", str(metadata.get("trainingData"))],
                ["runtimeServing", bool_label(metadata.get("runtimeServing"))],
                ["modelType", str(artifact_metadata.get("modelType", "n/a"))],
                ["artifactVersion", str(artifact_metadata.get("artifactVersion", "n/a"))],
                ["artifactSchemaVersion", str(artifact_metadata.get("artifactSchemaVersion", "n/a"))],
            ],
        ),
        "",
        "## Training Data Provenance",
        "",
        markdown_table(
            ["Field", "Value"],
            [
                ["Input directory", str(artifact_metadata.get("inputDir", "n/a"))],
                ["Trainer", str(artifact_metadata.get("trainer", "n/a"))],
                ["Generated at", str(artifact_metadata.get("generatedAt", "n/a"))],
                ["Feature rows", metric_label(summary["featureSummary"].get("rowCount"))],
                ["Feature count", metric_label(summary["featureSummary"].get("featureCount"))],
            ],
        ),
        "",
        "## Evaluation Summary",
        "",
        markdown_table(
            ["Metric", "Value"],
            [
                ["Evaluation type", str(summary["evaluationMetadata"].get("evaluationType", "n/a"))],
                ["Evaluation result rows", metric_label(summary.get("predictionResultRows"))],
                ["Overall accuracy", metric_label(evaluation_overall.get("accuracy"))],
                ["Overall precision", metric_label(evaluation_overall.get("precision"))],
                ["Overall recall", metric_label(evaluation_overall.get("recall"))],
                ["False positives", metric_label(evaluation_overall.get("falsePositives"))],
                ["False negatives", metric_label(evaluation_overall.get("falseNegatives"))],
                ["Target coverage", metric_label(evaluation_overall.get("targetCoverage"))],
            ],
        ),
        "",
        "## Prediction Targets",
        "",
        markdown_table(
            ["Target", "Accuracy", "Precision", "Recall", "False positives", "False negatives", "Coverage", "Rows"],
            target_rows,
        ),
        "",
        "## Promotion Status",
        "",
        markdown_table(["Item", "Value"], promotion_rows),
        "",
        "## Known Limitations",
        "",
        *[f"- {item}" for item in summary["knownLimitations"]],
        "",
        "## Recommended Next Actions",
        "",
        *[f"- {item}" for item in summary["recommendedNextActions"]],
        "",
    ]
    return "\n".join(lines)


def write_json(path: Path, payload: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def generate_report(
    artifact_dir: Path,
    evaluation_dir: Path,
    output_md: Path,
    registry_path: Path | None = None,
    output_json: Path | None = None,
) -> dict[str, Path]:
    summary = build_summary(artifact_dir, evaluation_dir, registry_path)
    output_md.parent.mkdir(parents=True, exist_ok=True)
    output_md.write_text(render_markdown(summary), encoding="utf-8")
    outputs = {"markdown": output_md}
    if output_json is not None:
        write_json(output_json, summary)
        outputs["json"] = output_json
    return outputs


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate a V3 prediction analytics/governance report.")
    parser.add_argument("--artifact-dir", required=True, help="Directory containing V3 baseline prediction artifacts.")
    parser.add_argument("--evaluation-dir", required=True, help="Directory containing Phase 3L evaluation outputs.")
    parser.add_argument("--registry", help="Optional local promotion registry JSON path.")
    parser.add_argument("--output-md", default=str(DEFAULT_OUTPUT_MD), help="Markdown report output path.")
    parser.add_argument("--output-json", help="Optional JSON summary output path.")
    args = parser.parse_args()

    try:
        outputs = generate_report(
            Path(args.artifact_dir),
            Path(args.evaluation_dir),
            Path(args.output_md),
            Path(args.registry) if args.registry else None,
            Path(args.output_json) if args.output_json else None,
        )
    except GovernanceReportError as exc:
        print(f"V3 prediction governance report generation failed: {exc}", file=sys.stderr)
        return 1

    print("V3 prediction governance report generated:")
    for name, path in outputs.items():
        print(f"- {name}: {path}")
    print(NON_PRODUCTION_STATEMENT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

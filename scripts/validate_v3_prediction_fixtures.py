#!/usr/bin/env python3
"""Validate V3 synthetic prediction CSV fixtures.

This script is intentionally runtime-independent. It validates documentation
fixtures under docs/fixtures/v3/prediction and exits non-zero on integrity
errors.
"""

from __future__ import annotations

import argparse
import csv
from dataclasses import dataclass
from datetime import datetime
from pathlib import Path
from typing import Iterable


REPO_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_FIXTURE_DIR = REPO_ROOT / "docs" / "fixtures" / "v3" / "prediction"


class ValidationError(Exception):
    pass


@dataclass(frozen=True)
class TableSpec:
    file_name: str
    id_column: str | None
    required_columns: tuple[str, ...]


SPECS: dict[str, TableSpec] = {
    "telemetry": TableSpec(
        "telemetry_feature_windows.csv",
        None,
        (
            "subjectType",
            "subjectId",
            "shipmentId",
            "containerId",
            "deviceId",
            "eventWindowStart",
            "eventWindowEnd",
            "featureGeneratedAt",
            "asOfTimestamp",
            "windowSize",
            "temperatureMean",
            "temperatureMin",
            "temperatureMax",
            "temperatureVariance",
            "timeAboveLimitSeconds",
            "timeBelowLimitSeconds",
            "humidityMean",
            "humidityDeviationMean",
            "doorOpenCount",
            "telemetryCount",
            "missingTelemetrySeconds",
            "lastKnownLatitude",
            "lastKnownLongitude",
            "batteryVoltageMin",
            "sequenceGapCount",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "risk": TableSpec(
        "risk_transitions.csv",
        "riskStateId",
        (
            "riskStateId",
            "shipmentId",
            "containerId",
            "previousRiskLevel",
            "newRiskLevel",
            "transitionedAt",
            "transitionReason",
            "sourceEventId",
            "riskExplanationSummary",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "alerts": TableSpec(
        "alerts.csv",
        "alertId",
        (
            "alertId",
            "shipmentId",
            "containerId",
            "severity",
            "reason",
            "lifecycle",
            "createdAt",
            "sourceEventId",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "decisions": TableSpec(
        "decisions.csv",
        "decisionId",
        (
            "decisionId",
            "shipmentId",
            "customerId",
            "containerId",
            "decidedAt",
            "outcome",
            "source",
            "reason",
            "humanApprovalRequired",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "approvals": TableSpec(
        "approvals.csv",
        "approvalId",
        (
            "approvalId",
            "decisionId",
            "requestedAt",
            "approvalStatus",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "incidents": TableSpec(
        "incidents.csv",
        "incidentId",
        (
            "incidentId",
            "incidentType",
            "severity",
            "openedAt",
            "status",
            "shipmentId",
            "containerId",
            "customerId",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "replay": TableSpec(
        "replay_runs.csv",
        "replayRunId",
        (
            "replayRunId",
            "scenarioId",
            "startedAt",
            "entrypoint",
            "fixtureBacked",
            "productionData",
            "shipmentId",
            "containerId",
            "result",
            "dataOrigin",
        ),
    ),
    "domain": TableSpec(
        "domain_context_linkage.csv",
        "shipmentId",
        (
            "shipmentId",
            "customerId",
            "commodityIds",
            "slaPolicyId",
            "laneId",
            "carrierId",
            "originFacilityId",
            "destinationFacilityId",
            "plannedDepartureAt",
            "plannedArrivalAt",
            "domainContextSource",
            "domainContextVersion",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
    "labels": TableSpec(
        "labels.csv",
        "labelId",
        (
            "labelId",
            "shipmentId",
            "containerId",
            "predictionTarget",
            "labelName",
            "labelValue",
            "labelObservedAt",
            "predictionHorizonStart",
            "predictionHorizonEnd",
            "labelSource",
            "labelQuality",
            "censoringFlag",
            "dataOrigin",
            "fixtureBacked",
            "productionData",
        ),
    ),
}


VALID_TARGETS = {
    "temperature_excursion_probability",
    "sla_breach_probability",
    "spoilage_risk",
    "telemetry_loss_probability",
    "compressor_failure_probability",
}

EXPECTED_LABEL_NAMES = {
    "temperature_excursion_probability": "temperatureExcursionOccurred",
    "sla_breach_probability": "slaBreached",
    "spoilage_risk": "spoilageOccurred",
    "telemetry_loss_probability": "communicationLoss",
    "compressor_failure_probability": "compressorFailure",
}

VALID_RISK_LEVELS = {"SAFE", "WARNING", "CRITICAL"}
VALID_SCENARIOS = {
    "shp-pred-normal-001",
    "shp-pred-warning-001",
    "shp-pred-critical-001",
    "shp-pred-recovered-001",
    "shp-pred-sla-risk-001",
    "shp-pred-telemetry-loss-001",
}
LEAKAGE_COLUMNS = {
    "labelId",
    "labelName",
    "labelValue",
    "labelObservedAt",
    "actualArrivalAt",
    "closedAt",
    "resolvedAt",
    "executionOutcome",
    "temperatureExcursionOccurred",
    "slaBreached",
    "spoilageOccurred",
    "communicationLoss",
    "compressorFailure",
}


def parse_ts(value: str, field: str, row_id: str, errors: list[str]) -> datetime | None:
    if not value:
        return None
    try:
        return datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError:
        errors.append(f"{row_id}: invalid timestamp in {field}: {value}")
        return None


def read_table(root: Path, spec: TableSpec, errors: list[str]) -> list[dict[str, str]]:
    path = root / spec.file_name
    if not path.exists():
        errors.append(f"missing fixture file: {spec.file_name}")
        return []
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        fieldnames = reader.fieldnames or []
        missing = [column for column in spec.required_columns if column not in fieldnames]
        if missing:
            errors.append(f"{spec.file_name}: missing required columns: {', '.join(missing)}")
        return [{key: (value or "").strip() for key, value in row.items()} for row in reader]


def require_unique(table_name: str, rows: Iterable[dict[str, str]], id_column: str, errors: list[str]) -> set[str]:
    seen: set[str] = set()
    for row in rows:
        row_id = row.get(id_column, "")
        if not row_id:
            errors.append(f"{table_name}: missing id column value {id_column}")
            continue
        if row_id in seen:
            errors.append(f"{table_name}: duplicate {id_column}: {row_id}")
        seen.add(row_id)
    return seen


def require_ref(source: str, value: str, target_name: str, target_ids: set[str], errors: list[str]) -> None:
    if value and value not in target_ids:
        errors.append(f"{source}: unknown {target_name}: {value}")


def validate_provenance(table_name: str, rows: Iterable[dict[str, str]], errors: list[str]) -> None:
    for index, row in enumerate(rows, start=1):
        row_id = row.get("labelId") or row.get("shipmentId") or row.get("decisionId") or row.get("alertId") or f"row {index}"
        if row.get("dataOrigin") != "SIMULATED":
            errors.append(f"{table_name}:{row_id}: dataOrigin must be SIMULATED")
        if row.get("fixtureBacked") != "true":
            errors.append(f"{table_name}:{row_id}: fixtureBacked must be true")
        if row.get("productionData") != "false":
            errors.append(f"{table_name}:{row_id}: productionData must be false")


def validate_prediction_fixtures(root: Path = DEFAULT_FIXTURE_DIR) -> list[str]:
    errors: list[str] = []
    tables = {name: read_table(root, spec, errors) for name, spec in SPECS.items()}

    ids: dict[str, set[str]] = {}
    for name, spec in SPECS.items():
        if spec.id_column:
            ids[name] = require_unique(name, tables[name], spec.id_column, errors)
        validate_provenance(name, tables[name], errors)

    domain_by_shipment = {row["shipmentId"]: row for row in tables["domain"] if row.get("shipmentId")}
    shipment_ids = set(domain_by_shipment)
    container_by_shipment = {row["shipmentId"]: row.get("containerId", "") for row in tables["telemetry"]}
    customer_by_shipment = {row["shipmentId"]: row.get("customerId", "") for row in tables["domain"]}

    if not VALID_SCENARIOS.issubset(shipment_ids):
        missing = sorted(VALID_SCENARIOS - shipment_ids)
        errors.append(f"domain: missing required synthetic scenarios: {', '.join(missing)}")

    telemetry_columns = set((root / SPECS["telemetry"].file_name).read_text(encoding="utf-8").splitlines()[0].split(","))
    leaked = sorted(LEAKAGE_COLUMNS & telemetry_columns)
    if leaked:
        errors.append(f"telemetry_feature_windows.csv: leakage-like feature columns present: {', '.join(leaked)}")

    for row in tables["telemetry"]:
        row_id = row.get("shipmentId", "telemetry row")
        require_ref(f"telemetry:{row_id}", row.get("shipmentId", ""), "shipmentId", shipment_ids, errors)
        start = parse_ts(row.get("eventWindowStart", ""), "eventWindowStart", row_id, errors)
        end = parse_ts(row.get("eventWindowEnd", ""), "eventWindowEnd", row_id, errors)
        generated = parse_ts(row.get("featureGeneratedAt", ""), "featureGeneratedAt", row_id, errors)
        as_of = parse_ts(row.get("asOfTimestamp", ""), "asOfTimestamp", row_id, errors)
        if start and end and start > end:
            errors.append(f"telemetry:{row_id}: eventWindowStart must be <= eventWindowEnd")
        if end and generated and end > generated:
            errors.append(f"telemetry:{row_id}: eventWindowEnd must be <= featureGeneratedAt")
        if generated and as_of and generated > as_of:
            errors.append(f"telemetry:{row_id}: featureGeneratedAt must be <= asOfTimestamp")

    for table_name in ("risk", "alerts", "decisions", "incidents", "replay", "labels"):
        for row in tables[table_name]:
            row_id = row.get("shipmentId", table_name)
            require_ref(f"{table_name}:{row_id}", row.get("shipmentId", ""), "shipmentId", shipment_ids, errors)
            expected_container = container_by_shipment.get(row.get("shipmentId", ""))
            if expected_container and row.get("containerId") and row["containerId"] != expected_container:
                errors.append(f"{table_name}:{row_id}: containerId does not match domain/telemetry linkage")

    for row in tables["risk"]:
        row_id = row.get("riskStateId", "risk row")
        if row.get("previousRiskLevel") not in VALID_RISK_LEVELS:
            errors.append(f"risk:{row_id}: invalid previousRiskLevel: {row.get('previousRiskLevel')}")
        if row.get("newRiskLevel") not in VALID_RISK_LEVELS:
            errors.append(f"risk:{row_id}: invalid newRiskLevel: {row.get('newRiskLevel')}")
        parse_ts(row.get("transitionedAt", ""), "transitionedAt", row_id, errors)

    for row in tables["alerts"]:
        row_id = row.get("alertId", "alert row")
        require_ref(f"alerts:{row_id}", row.get("linkedIncidentId", ""), "incidentId", ids.get("incidents", set()), errors)
        created = parse_ts(row.get("createdAt", ""), "createdAt", row_id, errors)
        for field_name in ("acknowledgedAt", "snoozedUntil", "resolvedAt"):
            value = parse_ts(row.get(field_name, ""), field_name, row_id, errors)
            if created and value and value < created:
                errors.append(f"alerts:{row_id}: {field_name} must be >= createdAt")

    for row in tables["decisions"]:
        row_id = row.get("decisionId", "decision row")
        require_ref(f"decisions:{row_id}", row.get("incidentId", ""), "incidentId", ids.get("incidents", set()), errors)
        require_ref(f"decisions:{row_id}", row.get("replayRunId", ""), "replayRunId", ids.get("replay", set()), errors)
        expected_customer = customer_by_shipment.get(row.get("shipmentId", ""))
        if expected_customer and row.get("customerId") != expected_customer:
            errors.append(f"decisions:{row_id}: customerId does not match shipment domain context")
        decided = parse_ts(row.get("decidedAt", ""), "decidedAt", row_id, errors)
        executed = parse_ts(row.get("executedAt", ""), "executedAt", row_id, errors)
        if decided and executed and executed < decided:
            errors.append(f"decisions:{row_id}: executedAt must be >= decidedAt")

    for row in tables["approvals"]:
        row_id = row.get("approvalId", "approval row")
        require_ref(f"approvals:{row_id}", row.get("decisionId", ""), "decisionId", ids.get("decisions", set()), errors)
        requested = parse_ts(row.get("requestedAt", ""), "requestedAt", row_id, errors)
        for field_name in ("approvedAt", "rejectedAt"):
            value = parse_ts(row.get(field_name, ""), field_name, row_id, errors)
            if requested and value and value < requested:
                errors.append(f"approvals:{row_id}: {field_name} must be >= requestedAt")

    for row in tables["incidents"]:
        row_id = row.get("incidentId", "incident row")
        opened = parse_ts(row.get("openedAt", ""), "openedAt", row_id, errors)
        closed = parse_ts(row.get("closedAt", ""), "closedAt", row_id, errors)
        if opened and closed and closed < opened:
            errors.append(f"incidents:{row_id}: closedAt must be >= openedAt")
        for replay_id in [value.strip() for value in row.get("linkedReplayRunIds", "").split(";") if value.strip()]:
            require_ref(f"incidents:{row_id}", replay_id, "replayRunId", ids.get("replay", set()), errors)

    for row in tables["replay"]:
        row_id = row.get("replayRunId", "replay row")
        require_ref(f"replay:{row_id}", row.get("incidentId", ""), "incidentId", ids.get("incidents", set()), errors)
        parse_ts(row.get("startedAt", ""), "startedAt", row_id, errors)

    for row in tables["domain"]:
        row_id = row.get("shipmentId", "domain row")
        departure = parse_ts(row.get("plannedDepartureAt", ""), "plannedDepartureAt", row_id, errors)
        arrival = parse_ts(row.get("plannedArrivalAt", ""), "plannedArrivalAt", row_id, errors)
        if departure and arrival and departure >= arrival:
            errors.append(f"domain:{row_id}: plannedDepartureAt must be before plannedArrivalAt")
        if not row.get("slaPolicyId", "").startswith("sla-"):
            errors.append(f"domain:{row_id}: invalid slaPolicyId: {row.get('slaPolicyId')}")

    for row in tables["labels"]:
        row_id = row.get("labelId", "label row")
        target = row.get("predictionTarget", "")
        if target not in VALID_TARGETS:
            errors.append(f"labels:{row_id}: invalid predictionTarget: {target}")
        expected_label = EXPECTED_LABEL_NAMES.get(target)
        if expected_label and row.get("labelName") != expected_label:
            errors.append(f"labels:{row_id}: labelName {row.get('labelName')} does not match {target}")
        horizon_start = parse_ts(row.get("predictionHorizonStart", ""), "predictionHorizonStart", row_id, errors)
        horizon_end = parse_ts(row.get("predictionHorizonEnd", ""), "predictionHorizonEnd", row_id, errors)
        observed = parse_ts(row.get("labelObservedAt", ""), "labelObservedAt", row_id, errors)
        if horizon_start and horizon_end and horizon_start >= horizon_end:
            errors.append(f"labels:{row_id}: predictionHorizonStart must be before predictionHorizonEnd")
        if horizon_end and observed and observed < horizon_end:
            errors.append(f"labels:{row_id}: labelObservedAt must be >= predictionHorizonEnd")

    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate V3 synthetic prediction fixture CSV files.")
    parser.add_argument("--fixtures-dir", default=str(DEFAULT_FIXTURE_DIR), help="Prediction fixture directory.")
    args = parser.parse_args()

    errors = validate_prediction_fixtures(Path(args.fixtures_dir))
    if errors:
        print("V3 prediction fixture validation failed:")
        for error in errors:
            print(f"- {error}")
        return 1
    print(f"V3 prediction fixture validation passed: {Path(args.fixtures_dir)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

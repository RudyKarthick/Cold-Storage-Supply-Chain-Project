from __future__ import annotations

import csv
import json
import sys
from pathlib import Path
from types import SimpleNamespace

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "training"))

import train


FIXTURE = Path(__file__).resolve().parents[2] / "training" / "fixtures" / "synthetic_rul_training.csv"


def test_dataset_validation_accepts_fixture() -> None:
    rows = train.load_rows(FIXTURE)

    assert len(rows) == 8
    train.validate_numeric_rows(rows)


def test_missing_required_column_fails(tmp_path: Path) -> None:
    broken = tmp_path / "broken.csv"
    with FIXTURE.open("r", encoding="utf-8", newline="") as source:
        reader = csv.DictReader(source)
        columns = [column for column in reader.fieldnames or [] if column != "remaining_useful_life_hours"]
        with broken.open("w", encoding="utf-8", newline="") as target:
            writer = csv.DictWriter(target, fieldnames=columns)
            writer.writeheader()
            for row in reader:
                row.pop("remaining_useful_life_hours", None)
                writer.writerow(row)

    with pytest.raises(train.TrainingDataError, match="remaining_useful_life_hours"):
        train.load_rows(broken)


def test_baseline_training_smoke_writes_metrics_and_artifacts(tmp_path: Path) -> None:
    results = train.train_from_csv(FIXTURE, tmp_path)

    assert {result.commodity for result in results} == {"mango", "salmon"}
    assert (tmp_path / "metrics.json").exists()
    assert (tmp_path / "mango_baseline_model.json").exists()
    assert (tmp_path / "salmon_baseline_model.json").exists()
    assert all(result.mae_hours >= 0.0 for result in results)
    assert {result.model_name for result in results} == {
        "cold-chain-rul-mango",
        "cold-chain-rul-salmon",
    }
    artifact = json.loads((tmp_path / "salmon_baseline_model.json").read_text(encoding="utf-8"))
    assert artifact["model_version"] == "cold-chain-rul-salmon:baseline-json/v1"
    assert artifact["artifact_version"] == "baseline-json/v1"
    assert artifact["data_contract_version"] == train.DATA_CONTRACT_VERSION
    assert artifact["training_timestamp"].endswith("Z")
    assert artifact["training_metrics"]["mae_hours"] >= 0.0


def test_cli_training_smoke(tmp_path: Path) -> None:
    exit_code = train.main(["--data", str(FIXTURE), "--output-dir", str(tmp_path)])

    assert exit_code == 0
    assert (tmp_path / "metrics.json").exists()


def test_optional_mlflow_logging_uses_fake_module(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    calls: list[tuple[str, object, object | None]] = []

    class FakeRun:
        def __enter__(self) -> FakeRun:
            calls.append(("start_run_enter", None, None))
            return self

        def __exit__(self, exc_type: object, exc: object, traceback: object) -> None:
            calls.append(("start_run_exit", None, None))

    fake_mlflow = SimpleNamespace(
        set_tracking_uri=lambda value: calls.append(("set_tracking_uri", value, None)),
        set_experiment=lambda value: calls.append(("set_experiment", value, None)),
        start_run=lambda run_name: calls.append(("start_run", run_name, None)) or FakeRun(),
        log_param=lambda key, value: calls.append(("log_param", key, value)),
        log_metric=lambda key, value: calls.append(("log_metric", key, value)),
        log_artifact=lambda path, artifact_path=None: calls.append(("log_artifact", path, artifact_path)),
    )
    monkeypatch.setitem(sys.modules, "mlflow", fake_mlflow)

    results = train.train_from_csv(FIXTURE, tmp_path)
    train.log_to_mlflow(
        results,
        FIXTURE,
        tmp_path,
        tracking_uri="file:///tmp/mlruns",
        experiment_name="test-rul-training",
    )

    assert ("set_tracking_uri", "file:///tmp/mlruns", None) in calls
    assert ("set_experiment", "test-rul-training", None) in calls
    assert ("log_param", "data_contract_version", train.DATA_CONTRACT_VERSION) in calls
    assert ("log_param", "salmon_model_name", "cold-chain-rul-salmon") in calls
    assert any(call[0] == "log_metric" and call[1] == "salmon_mae_hours" for call in calls)
    assert any(call[0] == "log_artifact" and call[2] == "models" for call in calls)
    assert any(call[0] == "log_artifact" and call[2] == "metrics" for call in calls)


def test_cli_mlflow_flag_uses_fake_module(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    calls: list[tuple[str, object, object | None]] = []

    class FakeRun:
        def __enter__(self) -> FakeRun:
            return self

        def __exit__(self, exc_type: object, exc: object, traceback: object) -> None:
            return None

    fake_mlflow = SimpleNamespace(
        set_tracking_uri=lambda value: calls.append(("set_tracking_uri", value, None)),
        set_experiment=lambda value: calls.append(("set_experiment", value, None)),
        start_run=lambda run_name: FakeRun(),
        log_param=lambda key, value: calls.append(("log_param", key, value)),
        log_metric=lambda key, value: calls.append(("log_metric", key, value)),
        log_artifact=lambda path, artifact_path=None: calls.append(("log_artifact", path, artifact_path)),
    )
    monkeypatch.setitem(sys.modules, "mlflow", fake_mlflow)

    exit_code = train.main([
        "--data",
        str(FIXTURE),
        "--output-dir",
        str(tmp_path),
        "--mlflow",
        "--tracking-uri",
        "file:///tmp/mlruns",
        "--experiment-name",
        "cli-test-rul-training",
    ])

    assert exit_code == 0
    assert ("set_experiment", "cli-test-rul-training", None) in calls

import json
import math

import pytest

import train as training
from conftest import ROOT
from ml_gate import check_report
from registry import activate, active_version, load_active


def edit(path, change):
    value = json.loads(path.read_text("utf-8"))
    change(value)
    path.write_text(json.dumps(value), "utf-8")


def test_activation_and_rollback(artifacts):
    for version in ("v1", "v2", "v1"):
        activate(artifacts, version)
        assert load_active(artifacts)[1]["modelVersion"] == version


def corrupt_model(package):
    (package / "model.joblib").write_bytes(b"broken")


def drop_checksum(package):
    edit(package / "metadata.json", lambda m: m.pop("trainSha256"))


def low_score(package):
    edit(package / "evaluation.json", lambda r: r["model"]["macro avg"].update({"f1-score": 0.5}))


def other_environment(package):
    edit(package / "metadata.json", lambda m: m.update(lockSha256="0" * 64))


def other_labels(package):
    edit(package / "metadata.json", lambda m: m.update(labels=["ENGINE"]))


@pytest.mark.parametrize("damage", [corrupt_model, drop_checksum, low_score, other_environment, other_labels])
def test_bad_candidate_does_not_replace_active_version(artifacts, damage):
    activate(artifacts, "v1")
    damage(artifacts / "v2")
    with pytest.raises(ValueError):
        activate(artifacts, "v2")
    assert active_version(artifacts) == "v1"


@pytest.mark.parametrize("version", ["../v1", "", "..", "v9"])
def test_rejects_bad_version_name(artifacts, version):
    with pytest.raises((ValueError, OSError)):
        activate(artifacts, version)


def test_published_version_is_never_overwritten(artifacts):
    before = (artifacts / "v1/model.joblib").read_bytes()
    with pytest.raises(FileExistsError):
        training.train("v1", "char", ROOT / "data", artifacts)
    assert (artifacts / "v1/model.joblib").read_bytes() == before


def test_failed_gate_publishes_nothing(tmp_path, monkeypatch):
    def fail(_):
        raise ValueError("ML-01")
    monkeypatch.setattr(training, "check_report", fail)
    with pytest.raises(ValueError):
        training.train("v3", "char", ROOT / "data", tmp_path / "out")
    assert not (tmp_path / "out").exists()


@pytest.mark.parametrize("score", [0.69, math.nan, None, True, 1.2])
def test_gate_rejects_bad_score(artifacts, score):
    report = json.loads((artifacts / "v2/evaluation.json").read_text("utf-8"))["model"]
    check_report(report)
    report["macro avg"]["f1-score"] = score
    with pytest.raises(ValueError):
        check_report(report)


def test_gate_rejects_missing_class(artifacts):
    report = json.loads((artifacts / "v2/evaluation.json").read_text("utf-8"))["model"]
    del report["GENERAL"]
    with pytest.raises(ValueError, match="GENERAL"):
        check_report(report)

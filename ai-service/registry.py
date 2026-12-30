"""Версиите на модела: проверка на пакет, активиране и връщане назад."""
import json
import os
from pathlib import Path

import joblib
import sklearn

from dataset import LABELS, sha256
from ml_gate import check_report

ROOT = Path(__file__).parent
REQUIRED = {"modelVersion", "labels", "artifactSha256", "trainSha256", "evaluationSha256", "lockSha256", "scikitLearn"}


def verify(version_dir, lock_path=ROOT / "requirements.lock.txt"):
    """Проверява пакета и чак след това зарежда модела. Връща (модел, метаданни)."""
    version_dir = Path(version_dir)
    metadata = json.loads((version_dir / "metadata.json").read_text(encoding="utf-8"))
    missing = REQUIRED - {key for key, value in metadata.items() if value}
    if missing:
        raise ValueError(f"В metadata.json липсва: {sorted(missing)}")
    if metadata["modelVersion"] != version_dir.name:
        raise ValueError("Версията в metadata.json не съвпада с папката")
    if metadata["labels"] != LABELS:
        raise ValueError("Класовете на модела не са тези на приложението")
    if metadata["scikitLearn"] != sklearn.__version__ or metadata["lockSha256"] != sha256(lock_path):
        raise ValueError("Моделът е обучен с други версии на библиотеките")
    check_report(json.loads((version_dir / "evaluation.json").read_text(encoding="utf-8"))["model"])
    # joblib може да изпълни код при зареждане, затова първо контролната сума
    if sha256(version_dir / "model.joblib") != metadata["artifactSha256"]:
        raise ValueError("Файлът на модела е повреден или подменен (SHA-256 не съвпада)")
    model = joblib.load(version_dir / "model.joblib")
    if set(model.classes_) != set(LABELS):
        raise ValueError("Моделът връща други класове")
    return model, metadata


def active_version(artifacts):
    return json.loads((Path(artifacts) / "active.json").read_text(encoding="utf-8"))["modelVersion"]


def activate(artifacts, version):
    """Сменя активната версия с една атомична операция. При проблем старата остава."""
    artifacts = Path(artifacts)
    if Path(version).name != version or version in ("", ".", ".."):
        raise ValueError("Невалидно име на версия")
    verify(artifacts / version)
    temporary = artifacts / "active.json.tmp"
    temporary.write_text(json.dumps({"modelVersion": version}) + "\n", encoding="utf-8", newline="\n")
    os.replace(temporary, artifacts / "active.json")


def load_active(artifacts):
    artifacts = Path(artifacts)
    return verify(artifacts / active_version(artifacts))

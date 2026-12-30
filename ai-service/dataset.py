"""Четене и проверка на данните за обучение и оценка."""
import hashlib
from pathlib import Path

import pandas as pd

# същите кодове като enum Specialization в Java приложението
LABELS = ["ENGINE", "TRANSMISSION", "ELECTRICAL", "BRAKES",
          "SUSPENSION", "AIR_CONDITIONING", "BODYWORK", "GENERAL"]
COLUMNS = ["id", "description", "specialization"]
MIN_TRAIN = 15
MIN_EVALUATION = 5


def load(path):
    return pd.read_csv(path, dtype=str, keep_default_na=False, encoding="utf-8")


def normalize(text):
    return " ".join(text.lower().split())


def sha256(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()


def validate(train, evaluation):
    """Хвърля ValueError, ако данните не стават за честно обучение и оценка."""
    for name, frame, minimum in (("train", train, MIN_TRAIN), ("evaluation", evaluation, MIN_EVALUATION)):
        if list(frame.columns) != COLUMNS:
            raise ValueError(f"{name}: очаквани колони {COLUMNS}")
        if (frame.description.str.strip() == "").any():
            raise ValueError(f"{name}: има празно описание")
        unknown = set(frame.specialization) - set(LABELS)
        if unknown:
            raise ValueError(f"{name}: непознат клас {sorted(unknown)}")
        counts = frame.specialization.value_counts()
        for label in LABELS:
            if counts.get(label, 0) < minimum:
                raise ValueError(f"{name}: клас {label} има {counts.get(label, 0)} примера, нужни са поне {minimum}")
        if frame.description.map(normalize).duplicated().any():
            raise ValueError(f"{name}: има повторени описания")
    ids = pd.concat([train.id, evaluation.id])
    if ids.duplicated().any():
        raise ValueError("Има повторени id")
    if set(train.description.map(normalize)) & set(evaluation.description.map(normalize)):
        raise ValueError("Едно и също описание е и в train, и в evaluation")

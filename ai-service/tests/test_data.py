import pytest

from conftest import ROOT
from dataset import LABELS, load, validate


@pytest.fixture
def frames():
    return load(ROOT / "data/train.csv"), load(ROOT / "data/evaluation.csv")


def test_real_data_is_valid(frames):
    validate(*frames)


def test_rejects_missing_class(frames):
    train, evaluation = frames
    with pytest.raises(ValueError, match="BRAKES"):
        validate(train, evaluation[evaluation.specialization != "BRAKES"])


def test_rejects_unknown_class(frames):
    train, evaluation = frames
    train.loc[0, "specialization"] = "PAINT"
    with pytest.raises(ValueError, match="непознат клас"):
        validate(train, evaluation)


def test_rejects_empty_text(frames):
    train, evaluation = frames
    train.loc[0, "description"] = "  "
    with pytest.raises(ValueError, match="празно"):
        validate(train, evaluation)


def test_rejects_leak_between_train_and_evaluation(frames):
    train, evaluation = frames
    evaluation.loc[0, "description"] = "  " + train.description[0].upper()
    with pytest.raises(ValueError, match="и в train, и в evaluation"):
        validate(train, evaluation)


def test_rejects_duplicate_ids(frames):
    train, evaluation = frames
    evaluation.loc[0, "id"] = train.id[0]
    with pytest.raises(ValueError, match="id"):
        validate(train, evaluation)


def test_labels_match_java_enum():
    source = (ROOT.parent / "src/main/java/bg/tuvarna/mechtech/model/enums/Specialization.java").read_text("utf-8")
    assert [line.split("(")[0].strip() for line in source.splitlines() if line.startswith("    ") and '("' in line] == LABELS

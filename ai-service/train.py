"""
Обучава модел и го публикува като неизменяема версия artifacts/<версия>/.

    python train.py --version v1 --features char
    python train.py --version v2 --features combined

Публикува се само ако данните са валидни и моделът минава прага ML-01.
Съществуваща версия не се презаписва.
"""
import argparse
import json
import platform
import shutil
import subprocess
import sys
import tempfile
import time
from datetime import datetime, timezone
from pathlib import Path

import joblib
import sklearn
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import classification_report
from sklearn.model_selection import StratifiedKFold, cross_val_score
from sklearn.pipeline import make_pipeline, make_union

import baseline
from dataset import LABELS, load, sha256, validate
from ml_gate import check_report

ROOT = Path(__file__).parent
SEED = 42
WORD = dict(analyzer="word", ngram_range=(1, 2), sublinear_tf=True)
# части от думи: "спирачка", "спирачките" и "спиране" имат общи парчета,
# което е важно за български, където думите се менят по род, число и член
CHAR = dict(analyzer="char_wb", ngram_range=(3, 5), sublinear_tf=True)
FEATURES = {"word": [WORD], "char": [CHAR], "combined": [CHAR, WORD]}


def build_model(features):
    vectorizers = [TfidfVectorizer(**settings) for settings in FEATURES[features]]
    return make_pipeline(make_union(*vectorizers),
                         LogisticRegression(alpha=0.1, max_iter=2000, random_state=SEED))


def report(expected, predicted):
    return classification_report(expected, predicted, labels=LABELS, output_dict=True, zero_division=0)


def git_commit():
    """Commit-ът на кода. Ако има незаписани промени, това се отбелязва."""
    try:
        commit = subprocess.run(["git", "rev-parse", "HEAD"], cwd=ROOT, capture_output=True, text=True, check=True)
        dirty = subprocess.run(["git", "status", "--porcelain", "--", "*.py", "data", "requirements.lock.txt"],
                               cwd=ROOT, capture_output=True, text=True, check=True)
        return commit.stdout.strip() + ("-dirty" if dirty.stdout.strip() else "")
    except (OSError, subprocess.CalledProcessError):
        return None


def latency_ms(model, texts, warmup=10, requests=100):
    times = []
    for i in range(warmup + requests):
        started = time.perf_counter()
        model.predict_proba([texts[i % len(texts)]])
        if i >= warmup:
            times.append((time.perf_counter() - started) * 1000)
    times.sort()
    return {"p50": round(times[49], 3), "p95": round(times[94], 3), "max": round(times[-1], 3)}


def write_json(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def train(version, features, data_dir, output_dir):
    if not version.replace(".", "").replace("-", "").isalnum():
        raise ValueError("Невалидно име на версия")
    target = output_dir / version
    if target.exists():
        raise FileExistsError(f"Версия {version} вече съществува и не се презаписва")

    train_path, evaluation_path = data_dir / "train.csv", data_dir / "evaluation.csv"
    train_set, evaluation = load(train_path), load(evaluation_path)
    validate(train_set, evaluation)

    # изборът между версиите е по cross-validation само върху train
    folds = StratifiedKFold(n_splits=5, shuffle=True, random_state=SEED)
    cv = cross_val_score(build_model(features), train_set.description, train_set.specialization,
                         cv=folds, scoring="f1_macro")

    model = build_model(features)
    model.fit(train_set.description, train_set.specialization)
    predicted = model.predict(evaluation.description)
    evaluation_report = {
        "model": report(evaluation.specialization, predicted),
        "baseline": report(evaluation.specialization, evaluation.description.map(baseline.predict)),
        "crossValidationMacroF1": {"mean": round(cv.mean(), 4), "std": round(cv.std(), 4)},
        "errors": [{"id": i, "expected": e, "predicted": p} for i, e, p in
                   zip(evaluation.id, evaluation.specialization, predicted) if e != p],
    }
    check_report(evaluation_report["model"])

    # всичко се пише във временна папка и се мести наведнъж - няма наполовина записана версия
    output_dir.mkdir(parents=True, exist_ok=True)
    staging = Path(tempfile.mkdtemp(prefix=".staging-", dir=output_dir))
    try:
        joblib.dump(model, staging / "model.joblib", compress=3)
        write_json(staging / "evaluation.json", evaluation_report)
        write_json(staging / "metadata.json", {
            "modelVersion": version,
            "features": features,
            "trainedAt": datetime.now(timezone.utc).isoformat(timespec="seconds"),
            "codeCommit": git_commit(),
            "python": platform.python_version(),
            "scikitLearn": sklearn.__version__,
            "labels": LABELS,
            "trainRows": len(train_set),
            "evaluationRows": len(evaluation),
            "trainSha256": sha256(train_path),
            "evaluationSha256": sha256(evaluation_path),
            "lockSha256": sha256(ROOT / "requirements.lock.txt"),
            "artifactSha256": sha256(staging / "model.joblib"),
            "artifactBytes": (staging / "model.joblib").stat().st_size,
            "latencyMs": latency_ms(model, list(evaluation.description)),
            "report": "evaluation.json",
        })
        staging.chmod(0o755)
        staging.rename(target)
    except BaseException:
        shutil.rmtree(staging, ignore_errors=True)
        raise
    return evaluation_report


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", required=True)
    parser.add_argument("--features", choices=FEATURES, default="char")
    parser.add_argument("--data", type=Path, default=ROOT / "data")
    parser.add_argument("--output", type=Path, default=ROOT / "artifacts")
    args = parser.parse_args()
    try:
        result = train(args.version, args.features, args.data, args.output)
    except (OSError, ValueError) as error:
        print("BLOCK:", error, file=sys.stderr)
        sys.exit(1)
    print(f"{args.version} ({args.features})")
    print(f"  правила  macro-F1: {result['baseline']['macro avg']['f1-score']:.3f}")
    print(f"  модел    macro-F1: {result['model']['macro avg']['f1-score']:.3f}")
    print(f"  5-fold CV върху train: {result['crossValidationMacroF1']['mean']:.3f}"
          f" ± {result['crossValidationMacroF1']['std']:.3f}")
    print(f"  грешки: {len(result['errors'])}")

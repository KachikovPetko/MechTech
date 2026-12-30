"""
Праг за качество (ML-01): macro-F1 >= 0.70 и оценени примери за всеки клас.

    python ml_gate.py artifacts/v2/evaluation.json
"""
import json
import math
import sys
from pathlib import Path

from dataset import LABELS

MIN_MACRO_F1 = 0.70


def _number(value):
    return isinstance(value, (int, float)) and not isinstance(value, bool) and math.isfinite(value)


def check_report(report):
    for label in LABELS:
        support = report.get(label, {}).get("support")
        if not _number(support) or support <= 0:
            raise ValueError(f"Няма оценени примери за клас {label}")
    score = report.get("macro avg", {}).get("f1-score")
    if not _number(score) or not MIN_MACRO_F1 <= score <= 1:
        raise ValueError(f"ML-01 не е изпълнено: macro-F1 = {score}, нужно е поне {MIN_MACRO_F1}")
    return score


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    try:
        result = check_report(json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))["model"])
    except (OSError, ValueError, KeyError, TypeError, AttributeError, IndexError) as error:
        print("BLOCK:", error, file=sys.stderr)
        sys.exit(1)
    print(f"PASS: има примери за всеки клас, macro-F1 = {result:.3f}")

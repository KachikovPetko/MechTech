"""
Активира версия на модела (или връща стара). После услугата се рестартира.

    python activate.py v2
    docker compose restart ai-service
"""
import sys

from registry import ROOT, activate

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    try:
        activate(ROOT / "artifacts", sys.argv[1])
    except (OSError, ValueError, KeyError, IndexError) as error:
        print("BLOCK:", error, file=sys.stderr)
        sys.exit(1)
    print("Активна версия:", sys.argv[1])

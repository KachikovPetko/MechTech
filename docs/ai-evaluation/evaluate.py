"""
Оценка на AI асистента: праща всяко описание от cases.json към /api/ai/diagnose
и сравнява предложената специализация с очакваната.

    python docs/ai-evaluation/evaluate.py http://localhost:8080 admin admin123
"""
import base64
import json
import pathlib
import sys
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")

base, user, password = (sys.argv[1:4] + ["http://localhost:8080", "admin", "admin123"][len(sys.argv) - 1:])[:3]
cases = json.loads((pathlib.Path(__file__).parent / "cases.json").read_text(encoding="utf-8"))
auth = base64.b64encode(f"{user}:{password}".encode()).decode()

rows, correct, total_ms, llm_count = [], 0, 0, 0
for case in cases:
    body = json.dumps({"problemDescription": case["text"]}, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(f"{base}/api/ai/diagnose", data=body, method="POST", headers={
        "Content-Type": "application/json; charset=utf-8", "Authorization": f"Basic {auth}"})
    with urllib.request.urlopen(req, timeout=120) as resp:
        s = json.loads(resp.read().decode("utf-8"))
    ok = s["specialization"] == case["expected"]
    correct += ok
    total_ms += s["durationMs"]
    llm_count += s["source"] == "llm"
    rows.append((case["text"], case["expected"], s["specialization"], s["priority"], s["durationMs"],
                 "да" if ok else "не", s["causes"][0]))

out = ["| Описание | Очаквано | Предложено | Приоритет | Време (ms) | Вярно | Първа причина |",
       "|---|---|---|---|---|---|---|"]
out += [f"| {r[0]} | {r[1]} | {r[2]} | {r[3]} | {r[4]} | {r[5]} | {r[6]} |" for r in rows]
out.append("")
out.append(f"Точност: {correct}/{len(cases)} ({100 * correct // len(cases)}%), "
           f"средно време: {total_ms // len(cases)} ms, отговори от модела: {llm_count}/{len(cases)}")
result = "\n".join(out)
(pathlib.Path(__file__).parent / "results.md").write_text(result + "\n", encoding="utf-8")
print(result)

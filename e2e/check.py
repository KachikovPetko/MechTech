"""
E2E проверка на цялата система през REST API: Spring + PostgreSQL + Python модел.

    python e2e/check.py http://127.0.0.1:19001

--without-model проверява, че работата продължава при спряна AI услуга.
"""
import base64
import json
import sys
import time
import urllib.request

sys.stdout.reconfigure(encoding="utf-8")
base = sys.argv[1]
without_model = "--without-model" in sys.argv
auth = "Basic " + base64.b64encode(b"reception:demo123").decode()


def call(method, path, body=None):
    request = urllib.request.Request(base + path, method=method,
                                     data=json.dumps(body).encode() if body is not None else None,
                                     headers={"Authorization": auth, "Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def check(name, condition, detail=""):
    print("PASS" if condition else "FAIL", name, detail)
    if not condition:
        sys.exit(1)


text = "Спирачките пищят и педалът пропада"
car = call("GET", "/api/cars")
car = (car if isinstance(car, list) else car["content"])[0]
before = len(call("GET", "/api/orders"))

started = time.monotonic()
suggestion = call("POST", "/api/ai/diagnose", {"problemDescription": text, "carId": car["id"]})
elapsed = round((time.monotonic() - started) * 1000)
check("специализацията е вярна", suggestion["specialization"] == "BRAKES", suggestion["specialization"])
if without_model:
    check("без модела решават правилата", suggestion["specializationSource"] == "rules")
    check("няма измислена версия", suggestion["classifierVersion"] is None)
    check("отговорът е в лимита", elapsed < 3000, f"{elapsed} ms")
else:
    check("решението е от обучения модел", suggestion["specializationSource"] == "classifier",
          f"{suggestion['classifierVersion']}, {suggestion['confidence']}, {elapsed} ms")
check("предложението не създава поръчка", len(call("GET", "/api/orders")) == before)

order = call("POST", "/api/orders", {
    "carId": car["id"], "mileage": 900000, "problemDescription": text, "priority": suggestion["priority"],
    "requiredSpecialization": suggestion["specialization"], "autoAssign": True})
check("поръчката е създадена", len(call("GET", "/api/orders")) == before + 1, f"id {order.get('id')}")

"""
HTTP услуга за класификация на проблема по специализация.

    GET  /health   200 + версията, ако има зареден проверен модел, иначе 503
    POST /suggest  {"description": "..."} -> {"specialization", "confidence", "modelVersion"}

Моделът се зарежда веднъж при старта. Тук няма обучение и текстът на клиента не се записва в лога.
"""
import logging
import os
import re
import sys
import time
import uuid
from pathlib import Path

from flask import Flask, g, jsonify, request

from registry import ROOT, load_active

MAX_DESCRIPTION = 4000
REQUEST_ID = re.compile(r"[A-Za-z0-9-]{1,64}")
log = logging.getLogger("ai-service")


def create_app(artifacts=None):
    app = Flask(__name__)
    app.config["MAX_CONTENT_LENGTH"] = 64 * 1024
    app.json.ensure_ascii = False
    artifacts = Path(artifacts or os.environ.get("MODEL_DIR", ROOT / "artifacts"))
    try:
        model, metadata = load_active(artifacts)
        version = metadata["modelVersion"]
        log.info("event=model_loaded modelVersion=%s", version)
    except Exception as error:  # без модел услугата остава жива, но не е готова
        model, version = None, None
        log.error("event=model_unavailable reason=%s", error)

    @app.before_request
    def start():
        incoming = request.headers.get("X-Request-Id", "")
        g.request_id = incoming if REQUEST_ID.fullmatch(incoming) else str(uuid.uuid4())
        g.started = time.perf_counter()

    @app.after_request
    def finish(response):
        response.headers["X-Request-Id"] = g.request_id
        if request.path != "/health":
            log.info("event=request path=%s status=%s ms=%.1f modelVersion=%s requestId=%s", request.path,
                     response.status_code, (time.perf_counter() - g.started) * 1000, version, g.request_id)
        return response

    @app.get("/health")
    def health():
        if model is None:
            return jsonify(status="DOWN"), 503
        return jsonify(status="UP", modelVersion=version)

    @app.post("/suggest")
    def suggest():
        if model is None:
            return jsonify(error="Няма зареден модел"), 503
        body = request.get_json(silent=True)
        description = body.get("description") if isinstance(body, dict) else None
        if not isinstance(description, str) or not description.strip():
            return jsonify(error="Полето description е задължително"), 400
        if len(description) > MAX_DESCRIPTION:
            return jsonify(error=f"Полето description е до {MAX_DESCRIPTION} знака"), 400
        probabilities = model.predict_proba([description])[0]
        best = probabilities.argmax()
        return jsonify(specialization=str(model.classes_[best]),
                       confidence=round(float(probabilities[best]), 4),
                       modelVersion=version)

    return app


if __name__ == "__main__":
    from waitress import serve

    logging.basicConfig(level=logging.INFO, stream=sys.stdout, format="%(asctime)s %(levelname)s %(message)s")
    serve(create_app(), host=os.environ.get("HOST", "127.0.0.1"), port=int(os.environ.get("PORT", "8000")), threads=4)

import logging

import pytest
from sklearn.pipeline import Pipeline

from app import create_app
from dataset import LABELS
from registry import activate


@pytest.fixture
def client(artifacts):
    activate(artifacts, "v2")
    return create_app(artifacts).test_client()


def test_health_shows_loaded_version(client):
    response = client.get("/health")
    assert (response.status_code, response.json) == (200, {"status": "UP", "modelVersion": "v2"})


def test_suggest_without_training(client, monkeypatch):
    monkeypatch.setattr(Pipeline, "fit", lambda *a, **k: pytest.fail("fit по време на заявка"))
    response = client.post("/suggest", json={"description": "Скърцат накладките при спиране"})
    assert response.status_code == 200
    assert response.json["specialization"] == "BRAKES"
    assert set(response.json) == {"specialization", "confidence", "modelVersion"}
    assert 1 / len(LABELS) <= response.json["confidence"] <= 1


@pytest.mark.parametrize("body", [{}, {"description": " "}, {"description": 5}, {"description": "а" * 4001}, [], None])
def test_invalid_input_is_400(client, body):
    assert client.post("/suggest", json=body).status_code == 400


def test_not_json_is_400(client):
    assert client.post("/suggest", data="{счупено").status_code == 400


def test_without_model_is_503(tmp_path):
    client = create_app(tmp_path).test_client()
    assert client.get("/health").status_code == 503
    assert client.post("/suggest", json={"description": "спирачки"}).status_code == 503


def test_damaged_model_is_not_loaded(artifacts):
    activate(artifacts, "v2")
    (artifacts / "v2/model.joblib").write_bytes(b"broken")
    assert create_app(artifacts).test_client().get("/health").status_code == 503


def test_request_id_is_returned_and_text_is_not_logged(client, caplog):
    with caplog.at_level(logging.INFO):
        response = client.post("/suggest", json={"description": "Тайно описание за спирачки"},
                               headers={"X-Request-Id": "abc-123"})
    assert response.headers["X-Request-Id"] == "abc-123"
    assert "requestId=abc-123" in caplog.text and "modelVersion=v2" in caplog.text
    assert "Тайно" not in caplog.text


def test_bad_request_id_is_replaced(client):
    response = client.post("/suggest", json={"description": "спирачки"}, headers={"X-Request-Id": "a b;c"})
    assert response.headers["X-Request-Id"] != "a b;c"

import pytest
from fastapi.testclient import TestClient

import app
import train


@pytest.fixture
def client(trained, monkeypatch):
    model_dir, _ = trained
    monkeypatch.setenv("MODEL_PATH", str(model_dir / "model.joblib"))
    with TestClient(app.app) as client:
        yield client


def test_health(client):
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_predict_returns_one_prediction_per_description(client):
    response = client.post("/predict", json={"descriptions": ["NETFLIX.COM", "UBER   *TRIP", "CVS/PHARMACY #1"]})

    assert response.status_code == 200
    predictions = response.json()["predictions"]
    assert len(predictions) == 3
    for prediction in predictions:
        assert prediction["category"] in train.CATEGORIES
        assert 0 <= prediction["confidence"] <= 1


def test_predict_knows_a_row_from_the_sample(client):
    response = client.post("/predict", json={"descriptions": ["NETFLIX.COM"]})

    assert response.json()["predictions"][0]["category"] == "ENTERTAINMENT"


def test_empty_list_is_rejected(client):
    response = client.post("/predict", json={"descriptions": []})

    assert response.status_code == 422


def test_too_many_descriptions_are_rejected(client):
    response = client.post("/predict", json={"descriptions": ["NETFLIX.COM"] * (app.MAX_DESCRIPTIONS + 1)})

    assert response.status_code == 422


def test_too_long_description_is_rejected(client):
    response = client.post("/predict", json={"descriptions": ["A" * (app.MAX_LENGTH + 1)]})

    assert response.status_code == 422


def test_missing_model_stops_startup(tmp_path, monkeypatch):
    monkeypatch.setenv("MODEL_PATH", str(tmp_path / "missing.joblib"))

    with pytest.raises(RuntimeError, match="train.py"):
        with TestClient(app.app):
            pass

import pytest
from fastapi.testclient import TestClient

from app.dependencies import get_model
from app.main import app


class FakeModel:
    """A fixed, fitted-looking model for HTTP-contract tests; the real trained model is covered in tests/domain."""

    def predict_proba(self, features):
        return [[0.3, 0.7] for _ in features]


@pytest.fixture
def client():
    app.dependency_overrides[get_model] = lambda: FakeModel()
    yield TestClient(app)
    app.dependency_overrides = {}


def test_u7_score_returns_probability_in_range(client):
    response = client.post("/score", json={"estimated_saving_vnd": 439000, "rides_count": 60})
    assert response.status_code == 200
    body = response.json()
    assert 0.0 <= body["acceptance_probability"] <= 1.0
    assert body["model_code"] == "TICKET_ACCEPT_LOGREG"


def test_u8_negative_saving_is_rejected_422(client):
    response = client.post("/score", json={"estimated_saving_vnd": -1, "rides_count": 10})
    assert response.status_code == 422


def test_u9_float_money_is_rejected_422_not_coerced(client):
    response = client.post("/score", json={"estimated_saving_vnd": 1000.5, "rides_count": 10})
    assert response.status_code == 422

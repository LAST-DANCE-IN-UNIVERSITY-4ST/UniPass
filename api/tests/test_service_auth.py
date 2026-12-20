import pytest
from fastapi.testclient import TestClient

from app.main import create_app


def test_render_requires_token(monkeypatch):
    monkeypatch.setenv("RENDER", "true")
    for token in ["", "   "]:
        monkeypatch.setenv("AI_SERVICE_TOKEN", token)
        with pytest.raises(RuntimeError, match="AI_SERVICE_TOKEN"):
            create_app()


def test_local_service_works_without_token(monkeypatch):
    monkeypatch.delenv("RENDER", raising=False)
    monkeypatch.delenv("AI_SERVICE_TOKEN", raising=False)
    with TestClient(create_app()) as client:
        assert client.get("/fraud/train-progress").status_code == 200


def test_only_health_is_public_and_auth_precedes_validation(monkeypatch):
    monkeypatch.setenv("RENDER", "true")
    monkeypatch.setenv("AI_SERVICE_TOKEN", "test-only")
    with TestClient(create_app()) as client:
        assert client.get("/health").json() == {"status": "ok"}
        assert client.get("/openapi.json").status_code == 401
        assert client.get("/fraud/train-progress", headers={"Authorization": "Bearer wrong"}).status_code == 401
        for path in ["/score", "/journeys/datasets/parse", "/journeys/train", "/fraud/models/train", "/fraud/score"]:
            assert client.post(path, content=b"invalid").status_code == 401

        client.headers["Authorization"] = "Bearer test-only"
        assert client.get("/fraud/train-progress").status_code == 200
        assert client.post("/score", json={}).status_code == 422

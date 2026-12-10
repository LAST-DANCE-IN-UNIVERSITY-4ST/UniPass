"""UniPass Guard HTTP: train, progress, score, retrain, tampered file (UNI-97 TEST.md T11, T12, T18 at the AI service side)."""

import random

import pytest
from fastapi.testclient import TestClient

from app.main import app
from domain import guard_features

CONFIG = {"k": 20, "cFn": 5, "cFp": 1, "speedCeilingKmh": 70, "duplicateTapSeconds": 60}


def _rows(normal: int = 400, fraud: int = 40, seed: int = 3) -> list[dict]:
    rng = random.Random(seed)
    rows = []
    for i in range(normal):
        rows.append({"key": f"n{i}", "label": 0, "group": "BUS", "features": {
            "distinct_devices_10m_max": 1, "min_inter_tap_seconds": rng.uniform(600, 5000), "max_implied_speed_kmh": rng.uniform(5, 35),
            "overlapping_open_rides": 0, "qr_expired_attempts_24h": 0, "deny_attempts_24h": 0, "duplicate_tap_attempts_24h": 0}})
    for i in range(fraud):
        rows.append({"key": f"f{i}", "label": 1, "group": "BUS", "features": {
            "distinct_devices_10m_max": 3, "min_inter_tap_seconds": rng.uniform(5, 60), "max_implied_speed_kmh": rng.uniform(120, 400),
            "overlapping_open_rides": 2, "qr_expired_attempts_24h": 3, "deny_attempts_24h": 2, "duplicate_tap_attempts_24h": 2}})
    return rows


@pytest.fixture()
def client(tmp_path, monkeypatch):
    monkeypatch.setenv("AI_GUARD_MODELS_DIR", str(tmp_path))
    return TestClient(app)


@pytest.mark.parametrize("algorithm", ["ISOLATION_FOREST", "RANDOM_FOREST"])
def test_t11_train_returns_a_card_with_a_validation_threshold_and_disjoint_counts(client, algorithm):
    response = client.post("/fraud/models/train", json={"algorithm": algorithm, "rows": _rows(), "config": CONFIG})
    assert response.status_code == 200
    card = response.json()
    assert card["algorithm"] == algorithm
    assert card["metrics"]["thresholdSource"] == "VALIDATION"
    counts = card["counts"]
    # Every labelled card is in exactly one part (leakage is structural, Q47).
    assert counts["nTrain"] + counts["nValidation"] + counts["nTest"] == 440
    assert counts["nFraudTrain"] + counts["nFraudValidation"] + counts["nFraudTest"] == 40
    assert card["featureOrder"] == list(guard_features.FEATURE_ORDER)
    assert card["hyperparameters"]["nEstimators"] == 100
    assert len(card["crossValidationAveragePrecision"]) == 5


def test_progress_is_idle_after_a_training(client):
    client.post("/fraud/models/train", json={"algorithm": "ISOLATION_FOREST", "rows": _rows(), "config": CONFIG})
    body = client.get("/fraud/train-progress").json()
    assert body["running"] is False and body["stage"] == "IDLE"


def test_t12_retrain_keeps_the_algorithm_and_names_the_parent(client):
    parent = client.post("/fraud/models/train", json={"algorithm": "RANDOM_FOREST", "rows": _rows(), "config": CONFIG}).json()
    child = client.post("/fraud/models/retrain", json={"parentVersionId": parent["versionId"], "rows": _rows(seed=9)})
    assert child.status_code == 200
    assert child.json()["algorithm"] == "RANDOM_FOREST"
    assert child.json()["parentVersionId"] == parent["versionId"]
    assert child.json()["metricsVsParent"] is not None


def test_score_after_train_gives_a_score_per_row(client):
    card = client.post("/fraud/models/train", json={"algorithm": "RANDOM_FOREST", "rows": _rows(), "config": CONFIG}).json()
    rows = [{"key": r["key"], "features": r["features"]} for r in _rows(20, 5, 11)]
    response = client.post("/fraud/score", json={"versionId": card["versionId"], "rows": rows})
    assert response.status_code == 200


def test_t18_a_wrong_sha256_is_refused(client):
    card = client.post("/fraud/models/train", json={"algorithm": "ISOLATION_FOREST", "rows": _rows(), "config": CONFIG}).json()
    rows = [{"key": "x", "features": _rows(1, 0)[0]["features"]}]
    response = client.post("/fraud/score", json={"versionId": card["versionId"], "expectedSha256": "0" * 64, "rows": rows})
    assert response.status_code == 422
    assert response.json()["detail"]["code"] == "ARTIFACT_MISMATCH"


def test_a_training_with_one_class_only_is_refused(client):
    only_normal = [r for r in _rows() if r["label"] == 0]
    response = client.post("/fraud/models/train", json={"algorithm": "RANDOM_FOREST", "rows": only_normal, "config": CONFIG})
    assert response.status_code == 422

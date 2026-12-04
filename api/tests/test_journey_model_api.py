"""UNI-91 TEST.md T89 to T97: the stateless HTTP surface of the journey-ranking model; nothing is written to disk."""

import threading

import pytest
from fastapi.testclient import TestClient
from helpers import builtin_queries, make_queries

from app.main import app
from app.routers import journey as journey_router

CANDIDATES = [
    {"id": "J1", "inVehicleMin": 30, "waitMin": 5, "walkMin": 2, "transfers": 1, "fareVnd": 8595},
    {"id": "J2", "inVehicleMin": 25, "waitMin": 9, "walkMin": 4, "transfers": 2, "fareVnd": 18625},
]
PROFILE = {"priority": "BALANCED", "hasPeriodTicket": False, "walletLow": False, "entitlements": ["FREE_POOR"]}


@pytest.fixture
def client():
    return TestClient(app)


def test_the_base_dataset_and_base_model_are_read_from_the_image(client):
    dataset = client.get("/journeys/builtin/dataset").json()
    model = client.get("/journeys/builtin/model").json()
    assert dataset["card"]["source"] == "BUILT_IN" and len(dataset["queries"]) == dataset["card"]["nQueries"]
    assert model["card"]["algorithm"] == "LOGIT" and "wait" in model["model"]


def test_rank_uses_the_weights_the_request_carries_and_the_base_model_otherwise(client):
    base = client.post("/journeys/rank", json={"candidates": CANDIDATES, "profile": PROFILE}).json()
    weights = client.get("/journeys/builtin/model").json()["model"]
    carried = client.post(
        "/journeys/rank",
        json={
            "candidates": CANDIDATES,
            "profile": PROFILE,
            "model": {"modelCode": "JOURNEY_RANK_MNL", "modelVersion": "v9", "betas": {k: weights[k] for k in ("in_vehicle", "wait", "walk", "transfer", "cost")}, "deltas": weights.get("deltas", {})},
        },
    ).json()
    assert carried["modelVersion"] == "v9"
    assert [r["id"] for r in carried["ranking"]] == [r["id"] for r in base["ranking"]]
    assert sum(r["probability"] for r in carried["ranking"]) == pytest.approx(1.0)


def test_train_returns_the_card_with_the_config_and_the_convergence(client):
    response = client.post(
        "/journeys/train",
        json={"queries": builtin_queries(), "dataSource": "BUILT_IN", "trainPercent": 70, "maxIterations": 30},
    )
    assert response.status_code == 200
    card = response.json()["card"]
    assert {k: card["config"][k] for k in ("trainPercent", "testPercent", "maxIterations", "seed")} == {"trainPercent": 70, "testPercent": 30, "maxIterations": 30, "seed": 42}
    assert card["convergence"][0]["iteration"] == 0 and card["iterations"] <= 30


@pytest.mark.parametrize("body", [{"trainPercent": 45}, {"trainPercent": 96}, {"initialBetas": [1, 2]}, {"l2Common": 0}, {"l2Entitlement": 500}, {"maxIterations": 5}, {"maxIterations": 101}], ids=["percent-low", "percent-high", "betas-two", "common-zero", "entitlement-high", "low", "high"])
def test_train_refuses_a_value_outside_the_choices(client, body):
    response = client.post("/journeys/train", json={"queries": make_queries(20), "dataSource": "UPLOADED", **body})
    assert response.status_code == 422


def test_train_with_too_few_queries_is_422_with_a_plain_message(client):
    response = client.post("/journeys/train", json={"queries": make_queries(5), "dataSource": "UPLOADED"})
    assert response.status_code == 422 and "10" in response.json()["detail"]


def test_a_second_training_at_the_same_time_is_409(client):
    assert journey_router._train_lock.acquire(blocking=False)
    try:
        response = client.post("/journeys/train", json={"queries": make_queries(20), "dataSource": "UPLOADED"})
    finally:
        journey_router._train_lock.release()
    assert response.status_code == 409
    assert isinstance(journey_router._train_lock, type(threading.Lock()))


def test_parse_returns_queries_and_keeps_nothing(client):
    csv = "query_id,priority,has_period_ticket,wallet_low,candidate_id,in_vehicle_min,wait_min,walk_min,transfers,fare_vnd,chosen\n" \
          "Q1,BALANCED,0,0,J1,30,5,2,1,8595,1\nQ1,BALANCED,0,0,J2,25,9,4,2,18625,0\n"
    parsed = client.post("/journeys/datasets/parse", content=csv.encode("utf-8"), headers={"content-type": "text/csv"})
    assert parsed.status_code == 200 and parsed.json()["card"]["nQueries"] == 1
    bad = client.post("/journeys/datasets/parse", content=b"a,b\n1,2\n", headers={"content-type": "text/csv"})
    assert bad.status_code == 422

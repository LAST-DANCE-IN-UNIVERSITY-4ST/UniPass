"""UNI-91 TEST.md T81, T83, T90 to T96, T105 to T109, T115, T116, U28, U29: the HTTP contract of the journey-ranking service."""

import pytest
from fastapi.testclient import TestClient
from helpers import make_candidate_sets, seed_builtin

from app.dependencies import get_journey_model
from app.main import app
from app.routers import journey as journey_router
from application.journey_dataset import build_samples, csv_text

SHARES = {"STUDENT": 40, "OFFICE": 20, "PASS": 20, "SENIOR": 20}
CANDIDATES = {
    "candidates": [
        {"id": "J1", "inVehicleMin": 33, "waitMin": 8, "walkMin": 1, "transfers": 1, "fareVnd": 23275},
        {"id": "J2", "inVehicleMin": 21, "waitMin": 13, "walkMin": 2, "transfers": 2, "fareVnd": 23044},
    ],
    "profile": {"priority": "BALANCED", "hasPeriodTicket": False, "walletLow": False},
}


@pytest.fixture
def client(tmp_path, monkeypatch):
    data_dir, models_dir = str(tmp_path / "data"), str(tmp_path / "models")
    seed_builtin(data_dir, 320)
    monkeypatch.setenv("AI_JOURNEY_DATA_DIR", data_dir)
    monkeypatch.setenv("AI_JOURNEY_MODELS_DIR", models_dir)
    get_journey_model.cache_clear()
    yield TestClient(app)
    get_journey_model.cache_clear()


def train(client, algorithm="LOGIT", dataset="builtin"):
    return client.post("/journeys/train", json={"datasetId": dataset, "algorithm": algorithm})


def test_u29_without_a_model_rank_and_card_answer_503(client):
    assert client.post("/journeys/rank", json=CANDIDATES).status_code == 503
    assert client.get("/journeys/model").status_code == 503


def test_u28_a_float_or_negative_number_in_a_whole_number_field_is_422(client):
    train(client)
    for field, value in (("fareVnd", 23275.5), ("fareVnd", -1), ("transfers", 1.0)):
        body = {**CANDIDATES, "candidates": [{**CANDIDATES["candidates"][0], field: value}]}
        assert client.post("/journeys/rank", json=body).status_code == 422


def test_t81_the_card_has_what_the_admin_screen_shows(client):
    train(client)
    card = client.get("/journeys/model").json()
    for key in ("versionId", "modelCode", "modelVersion", "algorithm", "datasetName", "trainedAt", "dataSource", "nQueries", "betas",
                "betaMeaning", "metrics", "sensitivity", "contribAvailable", "active"):
        assert key in card
    assert card["active"] is True and card["dataSource"] == "SIMULATED_ON_REAL_NETWORK"


def test_t95_t96_the_version_chosen_answers_rank_and_only_logit_has_a_factor_split(client):
    logit = train(client, "LOGIT").json()
    forest = train(client, "RANDOM_FOREST").json()
    assert client.post("/journeys/rank", json=CANDIDATES).json()["modelCode"] == "JOURNEY_RANK_MNL"  # training did not change it
    assert client.post(f"/journeys/versions/{forest['versionId']}/activate").status_code == 200
    ranked = client.post("/journeys/rank", json=CANDIDATES).json()
    assert ranked["modelCode"] == "JOURNEY_RANK_RF" and all(r["contrib"] == {} for r in ranked["ranking"])
    assert sum(r["probability"] for r in ranked["ranking"]) == pytest.approx(1.0)
    client.post(f"/journeys/versions/{logit['versionId']}/activate")
    back = client.post("/journeys/rank", json=CANDIDATES).json()
    assert back["modelCode"] == "JOURNEY_RANK_MNL" and all(len(r["contrib"]) == 5 for r in back["ranking"])


def test_t90_the_rows_come_in_pages_and_a_big_page_is_refused(client):
    first = client.get("/journeys/datasets/builtin/rows", params={"page": 0, "size": 20}).json()
    assert len(first["items"]) == 20 and first["total"] > 20
    assert client.get("/journeys/datasets/builtin/rows", params={"size": 500}).status_code == 422
    assert client.get("/journeys/datasets/nope/rows").status_code == 404


def test_t93_an_upload_is_text_csv_and_a_bad_one_is_422(client):
    good = csv_text(build_samples(make_candidate_sets(5), 1)).encode()
    ok = client.post("/journeys/datasets/upload", params={"name": "Tải lên"}, content=good, headers={"content-type": "text/csv"})
    assert ok.status_code == 200 and ok.json()["source"] == "UPLOADED"
    bad = client.post("/journeys/datasets/upload", content=b"a,b\n1,2\n", headers={"content-type": "text/csv"})
    assert bad.status_code == 422


def test_t111_a_taken_name_is_409(client):
    body = {"name": "Thử A", "nQueries": 50, "shares": SHARES, "seed": 1}
    assert client.post("/journeys/datasets/simulate", json=body).status_code == 200
    assert client.post("/journeys/datasets/simulate", json={**body, "name": " thử  a"}).status_code == 409


def test_t115_t116_a_dataset_can_be_deleted_except_the_built_in_one(client):
    made = client.post("/journeys/datasets/simulate", json={"name": "x", "nQueries": 50, "shares": SHARES, "seed": 1}).json()
    assert client.delete("/journeys/datasets/builtin").status_code == 409
    assert client.delete(f"/journeys/datasets/{made['datasetId']}").status_code == 204
    assert client.delete(f"/journeys/datasets/{made['datasetId']}").status_code == 404
    assert train(client, "LOGIT", made["datasetId"]).status_code == 404


def test_t105_to_t109_a_version_can_be_edited_and_deleted_but_not_while_in_service(client):
    first = train(client, "LOGIT").json()
    second = train(client, "DECISION_TREE").json()
    edited = client.put(f"/journeys/versions/{second['versionId']}", json={"label": "Bản thử A", "description": "ghi chú"})
    assert edited.status_code == 200 and edited.json()["label"] == "Bản thử A"
    assert client.put(f"/journeys/versions/{second['versionId']}", json={"label": "x" * 81, "description": ""}).status_code == 422
    assert client.put(f"/journeys/versions/{first['versionId']}", json={"label": "BẢN THỬ a", "description": ""}).status_code == 409
    assert client.put("/journeys/versions/nope", json={"label": "", "description": ""}).status_code == 404
    assert client.delete(f"/journeys/versions/{first['versionId']}").status_code == 409
    assert client.delete(f"/journeys/versions/{second['versionId']}").status_code == 204
    assert client.delete("/journeys/versions/nope").status_code == 404
    assert [v["versionId"] for v in client.get("/journeys/versions").json()] == [first["versionId"]]


def test_t83_a_second_training_while_another_change_runs_is_409(client):
    assert journey_router._write_lock.acquire(blocking=False)
    try:
        assert train(client).status_code == 409
    finally:
        journey_router._write_lock.release()
    assert train(client).status_code == 200


def test_an_unknown_algorithm_or_dataset_is_refused(client):
    assert client.post("/journeys/train", json={"datasetId": "builtin", "algorithm": "SVM"}).status_code == 422
    assert train(client, "LOGIT", "nope").status_code == 404

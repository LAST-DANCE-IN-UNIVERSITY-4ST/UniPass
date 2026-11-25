"""UNI-91 TEST.md T89, T94, T97, T105 to T108, T113, U30, U32, U42 to U48: training, versions and the version in service."""

import os

import pytest
from helpers import make_candidate_sets, seed_builtin

from application import journey_model_store as store
from application import journey_training as training
from application.journey_dataset import build_samples, csv_text
from application.journey_datasets import save_uploaded
from application.journey_errors import DuplicateNameError, LimitReachedError, VersionInUseError, VersionNotFoundError

ALGORITHMS = ("LOGIT", "DECISION_TREE", "RANDOM_FOREST", "GRADIENT_BOOSTING")


@pytest.fixture
def dirs(tmp_path):
    data_dir, models_dir = str(tmp_path / "data"), str(tmp_path / "models")
    seed_builtin(data_dir, 320)
    return data_dir, models_dir


def train(dirs, algorithm="LOGIT", dataset="builtin"):
    return training.train(dirs[0], dirs[1], dataset, algorithm)


def comparable(card):
    """A card without what changes on every run: the id, number, time."""
    return {k: v for k, v in card.items() if k not in ("versionId", "versionNo", "modelVersion", "trainedAt", "active")}


def test_u32_the_split_is_eighty_twenty_by_query_with_no_query_in_both():
    samples = build_samples(make_candidate_sets(10), 1)
    train_set, test_set = training.split_by_query(samples)
    assert (len(train_set), len(test_set)) == (8, 2)
    assert {s.query_id for s in train_set}.isdisjoint({s.query_id for s in test_set})


@pytest.mark.parametrize("algorithm", ALGORITHMS)
def test_t94_every_algorithm_makes_a_version_with_a_card(dirs, algorithm):
    card = train(dirs, algorithm)
    assert card["algorithm"] == algorithm and card["datasetId"] == "builtin"
    assert set(card["metrics"]) == {"alwaysFastest", "alwaysCheapest", "handWeights", "learnedModel"}
    assert all(0 <= m["top1"] <= 1 for m in card["metrics"].values())
    assert card["contribAvailable"] is (algorithm == "LOGIT")
    assert bool(card["betas"]) is (algorithm == "LOGIT") and bool(card["importance"]) is (algorithm != "LOGIT")


def test_u44_the_first_version_serves_and_later_ones_wait_to_be_chosen(dirs):
    first = train(dirs, "LOGIT")
    second = train(dirs, "DECISION_TREE")
    assert first["active"] is True and second["active"] is False
    assert store.active_version_id(dirs[1]) == first["versionId"]
    store.activate_version(dirs[1], second["versionId"])
    assert store.load_active_model(dirs[1]).algorithm == "DECISION_TREE"
    store.activate_version(dirs[1], first["versionId"])  # back to the older one
    assert store.load_active_model(dirs[1]).algorithm == "LOGIT"


def test_u30_u42_the_same_seed_dataset_and_algorithm_give_the_same_numbers(dirs):
    for algorithm in ("LOGIT", "RANDOM_FOREST"):
        a, b = train(dirs, algorithm), train(dirs, algorithm)
        assert comparable(a) == comparable(b)


def test_t89_fewer_than_three_hundred_queries_warn_but_still_give_a_result(tmp_path):
    data_dir, models_dir = str(tmp_path / "d"), str(tmp_path / "m")
    seed_builtin(data_dir, 120)
    card = training.train(data_dir, models_dir, "builtin", "LOGIT")
    assert card["enoughData"] is False and "120" in card["warning"] and card["metrics"]


def test_too_few_queries_cannot_train(tmp_path):
    data_dir, models_dir = str(tmp_path / "d"), str(tmp_path / "m")
    seed_builtin(data_dir, 6)
    with pytest.raises(ValueError, match="10"):
        training.train(data_dir, models_dir, "builtin", "LOGIT")


def test_an_uploaded_dataset_has_no_hidden_weights_so_no_sensitivity_run(dirs):
    rows = csv_text(build_samples(make_candidate_sets(60), 1)).replace(",STUDENT,", ",OUTSIDE,").replace(",OFFICE,", ",OUTSIDE,")
    rows = rows.replace(",PASS,", ",OUTSIDE,").replace(",SENIOR,", ",OUTSIDE,")
    uploaded = save_uploaded(dirs[0], "ngoài", rows.encode())
    card = train(dirs, "LOGIT", uploaded["datasetId"])
    assert card["sensitivity"] == {} and card["dataSource"] == "UPLOADED"


def test_an_unknown_algorithm_is_refused(dirs):
    with pytest.raises(ValueError):
        train(dirs, "SVM")


def test_t97_u43_the_twenty_first_version_is_refused_and_none_is_deleted(dirs):
    for _ in range(store.MAX_VERSIONS):
        train(dirs, "LOGIT")
    with pytest.raises(LimitReachedError):
        train(dirs, "LOGIT")
    assert len(store.list_versions(dirs[1])) == store.MAX_VERSIONS
    assert store.active_version_id(dirs[1]) == "v001-logit"


def test_u46_t105_an_edit_changes_only_the_name_and_the_note(dirs):
    card = train(dirs, "LOGIT")
    folder = os.path.join(dirs[1], "journey", "versions", card["versionId"])
    model_before = open(os.path.join(folder, "model.json"), encoding="utf-8").read()
    edited = store.update_version(dirs[1], card["versionId"], "  Bản   thử A ", "Ghi chú")
    assert edited["label"] == "Bản thử A" and edited["description"] == "Ghi chú"
    assert {k: v for k, v in edited.items() if k not in ("label", "description")} == {k: v for k, v in card.items() if k not in ("label", "description")} | {"active": True}
    assert open(os.path.join(folder, "model.json"), encoding="utf-8").read() == model_before


def test_t113_two_versions_cannot_share_a_name_but_empty_names_can(dirs):
    a, b = train(dirs, "LOGIT"), train(dirs, "DECISION_TREE")
    store.update_version(dirs[1], a["versionId"], "Bản chính", "")
    with pytest.raises(DuplicateNameError):
        store.update_version(dirs[1], b["versionId"], " bản  CHÍNH ", "")
    store.update_version(dirs[1], a["versionId"], "bản chính", "again")  # its own name
    store.update_version(dirs[1], a["versionId"], "", "")
    store.update_version(dirs[1], b["versionId"], "", "")
    with pytest.raises(VersionNotFoundError):
        store.update_version(dirs[1], "nope", "x", "")


def test_u47_t107_t108_the_version_in_service_cannot_be_deleted_another_can(dirs):
    a, b = train(dirs, "LOGIT"), train(dirs, "DECISION_TREE")
    with pytest.raises(VersionInUseError):
        store.delete_version(dirs[1], a["versionId"])
    assert store.active_version_id(dirs[1]) == a["versionId"]
    store.delete_version(dirs[1], b["versionId"])
    assert not os.path.exists(os.path.join(dirs[1], "journey", "versions", b["versionId"]))
    with pytest.raises(VersionNotFoundError):
        store.delete_version(dirs[1], b["versionId"])


def test_u48_a_deleted_version_number_is_not_given_again(dirs):
    train(dirs, "LOGIT"), train(dirs, "DECISION_TREE")
    third = train(dirs, "RANDOM_FOREST")
    store.delete_version(dirs[1], third["versionId"])
    assert store.next_version_no(dirs[1]) == 4
    assert train(dirs, "LOGIT")["versionNo"] == 4


def test_an_unsafe_version_id_is_not_found(dirs):
    train(dirs, "LOGIT")
    for bad in ("../x", "", "A B"):
        with pytest.raises(VersionNotFoundError):
            store.activate_version(dirs[1], bad)

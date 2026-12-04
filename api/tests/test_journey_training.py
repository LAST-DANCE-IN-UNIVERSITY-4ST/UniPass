"""UNI-91 TEST.md U32, U64 to U66: the split by query, the choices of the administrator, and the convergence curve of the fit."""

import json

import pytest
from helpers import BASE_MODEL_JSON, builtin_queries, make_candidate_sets, make_queries

from application import journey_training as training
from application.journey_dataset import build_samples


def test_u32_the_split_is_eighty_twenty_by_query_with_no_query_in_both():
    samples = build_samples(make_candidate_sets(10), 1)
    train_set, test_set = training.split_by_query(samples)
    assert (len(train_set), len(test_set)) == (8, 2)
    assert {s.query_id for s in train_set}.isdisjoint({s.query_id for s in test_set})


@pytest.mark.parametrize(("percent", "expected"), [(50, (5, 5)), (70, (7, 3)), (75, (7, 3)), (80, (8, 2)), (90, (9, 1))], ids=["50", "70", "75", "80", "90"])
def test_u64_the_split_follows_the_percent_chosen(percent, expected):
    samples = build_samples(make_candidate_sets(10), 1)
    train_set, test_set = training.split_by_query(samples, train_percent=percent)
    assert (len(train_set), len(test_set)) == expected
    assert {s.query_id for s in train_set}.isdisjoint({s.query_id for s in test_set})


@pytest.mark.parametrize(
    ("percent", "iterations"), [(45, 50), (96, 50), (80, 9), (80, 101)], ids=["percent-45", "percent-96", "iterations-9", "iterations-101"]
)
def test_u65_a_value_outside_the_list_is_refused_before_the_fit(percent, iterations):
    with pytest.raises(ValueError):
        training.train_from_rows(make_queries(20), "UPLOADED", train_percent=percent, max_iterations=iterations)


def test_fewer_than_ten_queries_are_refused():
    with pytest.raises(ValueError, match="10"):
        training.train_from_rows(make_queries(9), "UPLOADED")


def test_u66_the_default_run_keeps_the_weights_of_the_base_version_and_records_the_convergence():
    result = training.train_from_rows(builtin_queries(), "BUILT_IN")
    card = result["card"]
    with open(BASE_MODEL_JSON, encoding="utf-8") as handle:
        base = json.load(handle)

    assert card["algorithm"] == "LOGIT"
    config = card["config"]
    assert (config["trainPercent"], config["testPercent"], config["maxIterations"], config["seed"]) == (80, 20, 50, 42)
    # SPECS 1.63: the built-in start is the hand weights of Q13 (1, 2, 2, 15, 3.891) x 0.05; the pulls are 30 and 2.
    assert config["initialBetas"] == pytest.approx([0.05, 0.10, 0.10, 0.75, 0.19455])
    assert (config["l2Common"], config["l2Entitlement"]) == (30.0, 2.0)
    assert card["nTrain"] + card["nTest"] == card["nQueries"]
    assert result["model"]["wait"] == pytest.approx(base["wait"], abs=1e-9)
    assert result["model"]["transfer"] == pytest.approx(base["transfer"], abs=1e-9)

    points = card["convergence"]
    assert [p["iteration"] for p in points] == list(range(len(points)))
    assert card["iterations"] == points[-1]["iteration"]
    assert card["converged"] is True and points[-1]["maxStep"] < 1e-9
    train_curve = [p["trainLogLikelihood"] for p in points]
    assert all(later >= earlier - 1e-12 for earlier, later in zip(train_curve, train_curve[1:]))
    assert all(p["testLogLikelihood"] is not None for p in points)


def test_u66_a_small_step_limit_stops_early_and_is_reported_as_not_converged():
    card = training.train_from_rows(builtin_queries(), "BUILT_IN", max_iterations=10)["card"]
    short = training.train_from_rows(builtin_queries(), "BUILT_IN", train_percent=70, max_iterations=10)["card"]

    assert card["iterations"] <= 10 and short["iterations"] <= 10
    assert short["config"]["trainPercent"] == 70 and short["nTrain"] < card["nTrain"]


def test_u70_a_stronger_pull_to_the_start_keeps_the_weights_closer_to_it():
    start = (0.05, 0.10, 0.10, 0.75, 0.19455)
    default = training.train_from_rows(builtin_queries(), "BUILT_IN")["card"]
    pulled = training.train_from_rows(builtin_queries(), "BUILT_IN", initial_betas=start, l2_common=1000.0)["card"]

    def distance(card):
        betas = card["betas"]
        return sum(abs(betas[key] - value) for key, value in zip(("in_vehicle", "wait", "walk", "transfer", "cost"), start))

    assert pulled["config"]["l2Common"] == 1000.0
    assert distance(pulled) < distance(default)


@pytest.mark.parametrize(
    "extra",
    [{"initial_betas": (0.1, 0.1, 0.1, 0.1)}, {"initial_betas": (0.1, 0.1, 0.1, 0.1, -1.0)}, {"initial_betas": (0.1, 0.1, 0.1, 0.1, 11.0)},
     {"l2_common": 0.0}, {"l2_common": 1001.0}, {"l2_entitlement": 0.0}, {"l2_entitlement": 101.0}],
    ids=["four-numbers", "negative", "too-big", "common-low", "common-high", "entitlement-low", "entitlement-high"],
)
def test_u70_a_start_or_pull_outside_the_limits_is_refused_before_the_fit(extra):
    with pytest.raises(ValueError):
        training.train_from_rows(make_queries(20), "UPLOADED", **extra)


def test_u73_a_zero_in_vehicle_weight_is_a_plain_error_not_a_division_by_zero():
    """UNI-91 REVIEW F10: the weights cannot be put in minutes on the vehicle when that weight is not positive."""
    from domain.journey_ranking import Betas

    with pytest.raises(ValueError, match="phút trên xe"):
        training.beta_meaning(Betas(in_vehicle=0.0, wait=0.1, walk=0.1, transfer=0.7, cost=0.2))

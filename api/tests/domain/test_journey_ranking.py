"""UNI-91 TEST.md U23 to U27, U37, U38: the multinomial logit and the classifier path of the journey ranking."""

import math

import pytest

from domain.journey_ranking import (
    Betas,
    Candidate,
    Profile,
    classifier_features,
    contributions,
    cost_multiplier,
    rank,
    rank_with_classifier,
    softmax,
    utility,
)
from domain.scoring import ModelNotLoadedError

BETAS = Betas(in_vehicle=0.05, wait=0.09, walk=0.14, transfer=0.9, cost=0.12)
BALANCED = Profile("BALANCED", False, False)


def candidate(id_, fare=0, transfers=0, in_vehicle=10, wait=3, walk=2):
    return Candidate(id_, in_vehicle, wait, walk, transfers, fare)


def test_u23_equal_utilities_give_half_and_half():
    assert softmax([0.0, 0.0]) == [0.5, 0.5]


def test_u24_a_gap_of_ln3_gives_three_quarters_and_one_quarter():
    assert softmax([math.log(3), 0.0]) == pytest.approx([0.75, 0.25])


def test_u25_the_factor_shares_add_up_to_the_utility():
    c = candidate("J1", fare=8595, transfers=1)
    assert sum(contributions(c, BETAS, BALANCED).values()) == pytest.approx(utility(c, BETAS, BALANCED))


def test_u26_a_period_ticket_makes_the_fare_not_count():
    with_pass = Profile("BALANCED", True, False)
    cheap, dear = candidate("J1", fare=1000), candidate("J2", fare=25000)
    assert utility(cheap, BETAS, with_pass) == pytest.approx(utility(dear, BETAS, with_pass))


def test_u27_fewer_transfers_rank_first_when_nothing_else_differs():
    ranked = rank([candidate("J1", transfers=2), candidate("J2", transfers=0)], BALANCED, BETAS)
    assert [r.id for r in ranked] == ["J2", "J1"]


@pytest.mark.parametrize(
    ("profile", "expected"),
    [
        (Profile("BALANCED", False, False), 1.0),
        (Profile("FASTEST", False, False), 0.5),
        (Profile("SAVER", False, False), 2.0),
        (Profile("BALANCED", False, True), 1.5),
        (Profile("SAVER", True, True), 0.0),
    ],
    ids=["balanced", "fastest", "saver", "low-wallet", "pass-wins"],
)
def test_q13_the_fare_weight_factor_of_a_profile(profile, expected):
    assert cost_multiplier(profile) == expected


def test_no_betas_means_the_model_is_not_loaded():
    with pytest.raises(ModelNotLoadedError):
        rank([candidate("J1")], BALANCED, None)


class FakeClassifier:
    """Returns a fixed chance of "chosen" per row: the first row 0.6, the others 0.3 (SPECS 1.42)."""

    classes_ = [0, 1]

    def predict_proba(self, rows):
        return [[1 - p, p] for p in ([0.6] + [0.3] * (len(rows) - 1))]


def test_u37_classifier_probabilities_are_scaled_to_add_up_to_one():
    ranked = rank_with_classifier([candidate("J1"), candidate("J2"), candidate("J3")], BALANCED, FakeClassifier())
    assert [(r.id, r.probability) for r in ranked] == [("J1", pytest.approx(0.5)), ("J2", pytest.approx(0.25)), ("J3", pytest.approx(0.25))]
    assert all(r.contrib == {} for r in ranked)


def test_u38_classifier_features_carry_the_gap_to_the_best_candidate():
    rows = classifier_features([candidate("J1", transfers=1), candidate("J2", transfers=0)], BALANCED)
    extra_transfers = 7
    assert [row[extra_transfers] for row in rows] == [1, 0]

"""UNI-91 TEST.md U23 to U30: the logit utility, the probabilities that add up to one, and the entitlement weights."""

import pytest

from domain.journey_ranking import Betas, Candidate, Profile, rank, softmax, utility

BETAS = Betas(in_vehicle=1.0, wait=2.0, walk=2.0, transfer=15.0, cost=3.891, deltas={"FREE_ELDERLY": {"wait": 1.0, "walk": 3.0, "transfer": 5.0}})
FAST = Candidate("A", 20, 2, 1, 0, 8595)
SLOW = Candidate("B", 40, 2, 1, 0, 8595)


def test_u23_probabilities_add_up_to_one_and_the_shorter_journey_ranks_first():
    ranked = rank([SLOW, FAST], Profile("BALANCED", False, False), BETAS)
    assert [r.id for r in ranked] == ["A", "B"]
    assert sum(r.probability for r in ranked) == pytest.approx(1.0)


def test_u24_softmax_of_equal_utilities_is_even():
    assert softmax([-1.0, -1.0]) == pytest.approx([0.5, 0.5])


def test_u25_a_period_ticket_holder_does_not_weigh_the_fare():
    with_pass = Profile("BALANCED", True, False)
    without = Profile("BALANCED", False, False)
    assert utility(FAST, BETAS, with_pass) > utility(FAST, BETAS, without)


def test_u26_an_entitlement_with_extra_weights_dislikes_walking_more():
    walker = Candidate("W", 20, 2, 10, 0, 8595)
    plain = Profile("BALANCED", False, False)
    elderly = Profile("BALANCED", False, False, ("FREE_ELDERLY",))
    assert utility(walker, BETAS, elderly) < utility(walker, BETAS, plain)
    assert utility(FAST, BETAS, elderly) - utility(FAST, BETAS, plain) == pytest.approx(-(1.0 * 2 + 3.0 * 1))

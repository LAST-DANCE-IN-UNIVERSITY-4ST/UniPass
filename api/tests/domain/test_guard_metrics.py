"""UniPass Guard metrics and thresholds (UNI-97 TEST.md U8 to U14). Expected numbers come from the spec (de-xuat §3.4 to §3.7), not from the code."""

import pytest

from domain import guard_evaluation as ev
from domain import guard_explain, guard_forest, guard_isolation


def test_u8_class_weight_gives_the_rare_class_more_weight():
    # 2,163 cards, 2 classes, 63 fraud and 2,100 normal (de-xuat §3.4: w = n / (k * n_c)).
    assert guard_forest.class_weight(2163, 2, 63) == pytest.approx(17.17, abs=0.01)
    assert guard_forest.class_weight(2163, 2, 2100) == pytest.approx(0.515, abs=0.001)


def test_u9_percentile_rank_is_the_share_of_reference_scores_below():
    # Reference 0.1, 0.2, 0.3, 0.4 and a raw score 0.35 -> 3 of 4 are lower -> 0.75.
    assert guard_isolation.percentile_rank([0.1, 0.2, 0.3, 0.4], 0.35) == pytest.approx(0.75)


def test_u10_robust_z_and_zero_mad():
    # median 1, MAD 0.5, x 5 -> 0.6745 * 4 / 0.5 = 5.396 (de-xuat §3.7 gives 5.40).
    assert guard_explain.robust_z(5, 1, 0.5) == pytest.approx(5.40, abs=0.01)
    # MAD 0: the formula is undefined, so no z (Q11 a: such a feature uses the 99th percentile instead).
    assert guard_explain.robust_z(5, 1, 0) is None


def test_u11_precision_recall_f1_f2_accuracy_from_a_hand_example():
    # TP 40, FP 20, FN 10, TN 9,930 (de-xuat §3.5).
    labels = [1] * 40 + [0] * 20 + [1] * 10 + [0] * 9930
    flagged = [True] * 40 + [True] * 20 + [False] * 10 + [False] * 9930
    result = ev.evaluate_binary(labels, flagged)
    assert (result["tp"], result["fp"], result["fn"], result["tn"]) == (40, 20, 10, 9930)
    assert result["precision"] == pytest.approx(0.667, abs=0.001)
    assert result["recall"] == pytest.approx(0.800, abs=0.001)
    assert result["f1"] == pytest.approx(0.727, abs=0.001)
    assert result["f2"] == pytest.approx(0.769, abs=0.001)
    assert result["accuracy"] == pytest.approx(0.9970, abs=0.0001)


def test_u12_cost_weights_a_miss_five_times_a_false_alarm():
    # c_FN = 5, c_FP = 1 (de-xuat §3.6).
    assert ev.cost(25, 3, 5, 1) == 128
    assert ev.cost(10, 20, 5, 1) == 70
    assert ev.cost(4, 90, 5, 1) == 110


def test_u13_average_precision():
    assert ev.average_precision([1, 1, 0, 1]) == pytest.approx(0.917, abs=0.001)


def test_u14_precision_at_k_divides_by_k():
    assert ev.precision_at_k([1, 1, 0, 1], 3) == pytest.approx(0.667, abs=0.001)


def test_the_threshold_is_the_cheapest_candidate_and_measuring_with_a_given_tau_uses_it():
    labels = [1, 1, 0, 0, 0]
    scores = [0.9, 0.8, 0.7, 0.2, 0.1]
    tau, _ = ev.best_threshold(labels, scores, 5, 1)
    assert tau == 0.8  # flags both frauds, no false alarm
    # D9b: a threshold chosen elsewhere is applied as given on the measuring part.
    result = ev.evaluate_scores(labels, scores, 2, 5, 1, tau=0.7)
    assert result["tauStar"] == 0.7
    assert (result["tp"], result["fp"]) == (2, 1)

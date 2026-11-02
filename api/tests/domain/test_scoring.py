import os

import joblib
import pytest

from domain.scoring import predict_acceptance_probability

ARTIFACT_PATH = os.path.join(os.path.dirname(__file__), "..", "..", "models", "ticket_accept_logreg.joblib")


@pytest.fixture(scope="module")
def trained_model():
    return joblib.load(ARTIFACT_PATH)


def test_u5_probability_is_within_bounds(trained_model):
    probability = predict_acceptance_probability(0, 10, trained_model)
    assert 0.0 <= probability <= 1.0


def test_u6_probability_is_monotonic_in_saving(trained_model):
    higher = predict_acceptance_probability(1_000_000, 30, trained_model)
    lower = predict_acceptance_probability(100_000, 30, trained_model)
    assert higher >= lower

"""Application use case: score one recommendation request. Calls the domain, maps nothing HTTP-specific here."""

from __future__ import annotations

from domain.scoring import predict_acceptance_probability


def score_recommendation(estimated_saving_vnd: int, rides_count: int, model) -> float:
    return predict_acceptance_probability(estimated_saving_vnd, rides_count, model)

"""Pure prediction logic for the ticket-recommendation acceptance-probability model.

Does not import FastAPI or Pydantic (unipass-fastapi rule). Never reads or writes money: the only
inputs are an already-computed saving amount and a ride count (ADR-0003, "Sửa đổi 2026-11-02").
Source: docs/database/10-ai.md §4.2; .vibe/UNI-37/SPECS.md, PLAN.md §3.
"""

from __future__ import annotations


class ModelNotLoadedError(Exception):
    """Raised when the trained model artifact could not be loaded."""


def predict_acceptance_probability(estimated_saving_vnd: int, rides_count: int, model) -> float:
    """Probability in [0, 1] that the passenger accepts a recommendation with this saving and ride count."""
    if estimated_saving_vnd < 0 or rides_count < 0:
        raise ValueError("estimated_saving_vnd and rides_count must not be negative")
    if model is None:
        raise ModelNotLoadedError("the trained model has not been loaded")
    features = [[estimated_saving_vnd, rides_count]]
    probability = model.predict_proba(features)[0][1]
    return float(probability)

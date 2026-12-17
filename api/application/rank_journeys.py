"""Application use case: rank the journeys of one request with the weights it carries, or the base model of the image."""

from __future__ import annotations

from application.journey_model_store import JourneyModel
from domain.journey_ranking import Candidate, Profile, Ranked, rank
from domain.scoring import ModelNotLoadedError


def rank_journeys(candidates: list[Candidate], profile: Profile, model: JourneyModel | None) -> list[Ranked]:
    """The logit weights give probabilities and a factor split (SPECS 1.42, 1.56)."""
    if model is None:
        raise ModelNotLoadedError("the journey-ranking model has not been loaded")
    return rank(candidates, profile, model.betas)

"""Application use case: rank the journeys of one request with the model in service. Calls the domain, maps nothing HTTP-specific here."""

from __future__ import annotations

from application.journey_model_store import JourneyModel
from domain.journey_ranking import Candidate, Profile, Ranked, rank, rank_with_classifier
from domain.scoring import ModelNotLoadedError


def rank_journeys(candidates: list[Candidate], profile: Profile, model: JourneyModel | None) -> list[Ranked]:
    """The logit weights give probabilities and a factor split; a classifier gives probabilities only (SPECS 1.42)."""
    if model is None:
        raise ModelNotLoadedError("the journey-ranking model has not been loaded")
    if model.betas is not None:
        return rank(candidates, profile, model.betas)
    return rank_with_classifier(candidates, profile, model.classifier)

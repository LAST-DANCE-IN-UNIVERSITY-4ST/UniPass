"""Small builders shared by the journey-ranking tests. Candidate numbers are arbitrary features; no fare is calculated here."""

from __future__ import annotations

import os

from application.journey_dataset import build_samples, read_choices, samples_to_queries
from domain.journey_ranking import Candidate

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BUILTIN_CSV = os.path.join(BASE_DIR, "data", "datasets", "builtin", "journey_choices.csv")
BASE_MODEL_JSON = os.path.join(BASE_DIR, "models", "journey", "versions", "v001-logit", "model.json")


def make_candidate_sets(n: int) -> list[list[Candidate]]:
    """n queries with two or three candidates each, different from query to query and the same on every run."""
    sets = []
    for i in range(n):
        base = 10 + (i * 7) % 40
        sets.append(
            [
                Candidate("J1", base, 3 + i % 4, 1 + i % 3, 0, 3000 + 100 * (i % 9)),
                Candidate("J2", base - 4, 5, 2 + i % 5, 1 + i % 2, 3300 + 100 * (i % 7)),
                *([Candidate("J3", base + 6, 2, 0, 0, 2500)] if i % 3 == 0 else []),
            ]
        )
    return sets


def make_queries(n: int) -> list[dict]:
    """n queries as the server sends them to POST /journeys/train."""
    return samples_to_queries(build_samples(make_candidate_sets(n), 1))


def builtin_queries() -> list[dict]:
    """The queries of the base dataset shipped in the image."""
    return samples_to_queries(read_choices(BUILTIN_CSV))

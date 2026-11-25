"""Pure journey-ranking logic: a multinomial-logit (discrete choice) model.

Does not import FastAPI or Pydantic (unipass-fastapi rule). Never reads or writes money: the fare arrives as an
already-computed integer VND amount used only as a feature, and the result is a score and a probability, never an
amount (ADR-0003, extended by .vibe/UNI-91 Q34).
Source: docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md §5.2; .vibe/UNI-91/SPECS.md 1.22, 1.23.
"""

from __future__ import annotations

import math
from dataclasses import dataclass

from .scoring import ModelNotLoadedError

FEATURE_NAMES = ("in_vehicle", "wait", "walk", "transfer", "cost")

# SPECS Q13: the fare weight is x0.5 for the fastest priority, x2 for the saver priority, x1.5 on a low wallet.
PRIORITY_COST_MULTIPLIER = {"FASTEST": 0.5, "BALANCED": 1.0, "SAVER": 2.0}
LOW_WALLET_COST_MULTIPLIER = 1.5


@dataclass(frozen=True)
class Betas:
    """Disutility weights, all not negative: per minute on the vehicle, waiting, walking, per transfer, per 1,000 VND."""

    in_vehicle: float
    wait: float
    walk: float
    transfer: float
    cost: float


@dataclass(frozen=True)
class Candidate:
    """One journey after Spring Boot priced it. `fare_vnd` is the payable fare (0 with a pass), used only as a feature."""

    id: str
    in_vehicle_min: int
    wait_min: int
    walk_min: int
    transfers: int
    fare_vnd: int


@dataclass(frozen=True)
class Profile:
    priority: str
    has_period_ticket: bool
    wallet_low: bool


@dataclass(frozen=True)
class Ranked:
    id: str
    score: float
    probability: float
    contrib: dict


def cost_multiplier(profile: Profile) -> float:
    """A rider with a period ticket does not weigh the fare (SPECS 1.23); otherwise priority and low wallet scale it."""
    if profile.has_period_ticket:
        return 0.0
    multiplier = PRIORITY_COST_MULTIPLIER[profile.priority]
    return multiplier * LOW_WALLET_COST_MULTIPLIER if profile.wallet_low else multiplier


def contributions(candidate: Candidate, betas: Betas, profile: Profile) -> dict:
    """Each term of the utility, not positive; their sum is the utility (SPECS 1.26)."""
    return {
        "in_vehicle": -betas.in_vehicle * candidate.in_vehicle_min,
        "wait": -betas.wait * candidate.wait_min,
        "walk": -betas.walk * candidate.walk_min,
        "transfer": -betas.transfer * candidate.transfers,
        "cost": -betas.cost * cost_multiplier(profile) * (candidate.fare_vnd / 1000.0),
    }


def utility(candidate: Candidate, betas: Betas, profile: Profile) -> float:
    return sum(contributions(candidate, betas, profile).values())


def softmax(utilities: list[float]) -> list[float]:
    """Choice probabilities of a multinomial logit; shifted by the maximum so a large value does not overflow."""
    peak = max(utilities)
    exps = [math.exp(u - peak) for u in utilities]
    total = sum(exps)
    return [e / total for e in exps]


def rank(candidates: list[Candidate], profile: Profile, betas: Betas | None) -> list[Ranked]:
    """Order candidates by choice probability, highest first; equal probabilities keep the input order."""
    if betas is None:
        raise ModelNotLoadedError("the journey-ranking model has not been loaded")
    if not candidates:
        raise ValueError("at least one candidate is required")
    parts = [contributions(c, betas, profile) for c in candidates]
    scores = [sum(p.values()) for p in parts]
    probabilities = softmax(scores)
    order = sorted(range(len(candidates)), key=lambda i: (-probabilities[i], i))
    return [Ranked(candidates[i].id, scores[i], probabilities[i], parts[i]) for i in order]


# Features of one candidate for a binary classifier: the raw numbers, how far the candidate is from the best one of its
# query (a classifier scores rows one by one, so it needs the comparison in the row), and the rider profile (SPECS 1.42).
CLASSIFIER_FEATURE_NAMES = (
    "in_vehicle",
    "wait",
    "walk",
    "transfer",
    "cost",
    "extra_minutes",
    "extra_cost",
    "extra_transfers",
    "priority_fastest",
    "priority_saver",
    "has_period_ticket",
    "wallet_low",
)


def classifier_features(candidates: list[Candidate], profile: Profile) -> list[list[float]]:
    """One row per candidate: raw numbers, gap to the best candidate of the query, and the profile flags."""
    totals = [c.in_vehicle_min + c.wait_min + c.walk_min for c in candidates]
    fares = [c.fare_vnd / 1000.0 for c in candidates]
    best_total = min(totals)
    best_fare = min(fares)
    best_transfers = min(c.transfers for c in candidates)
    return [
        [
            c.in_vehicle_min,
            c.wait_min,
            c.walk_min,
            c.transfers,
            fares[i],
            totals[i] - best_total,
            fares[i] - best_fare,
            c.transfers - best_transfers,
            1.0 if profile.priority == "FASTEST" else 0.0,
            1.0 if profile.priority == "SAVER" else 0.0,
            1.0 if profile.has_period_ticket else 0.0,
            1.0 if profile.wallet_low else 0.0,
        ]
        for i, c in enumerate(candidates)
    ]


def classifier_probabilities(candidates: list[Candidate], profile: Profile, classifier) -> list[float]:
    """The classifier's chance that each candidate is the chosen one, scaled to add up to 1 within the query."""
    if classifier is None:
        raise ModelNotLoadedError("the journey-ranking model has not been loaded")
    if not candidates:
        raise ValueError("at least one candidate is required")
    column = list(classifier.classes_).index(1)
    raw = [float(row[column]) for row in classifier.predict_proba(classifier_features(candidates, profile))]
    total = sum(raw)
    return [r / total for r in raw] if total > 0 else [1.0 / len(raw)] * len(raw)


def rank_with_classifier(candidates: list[Candidate], profile: Profile, classifier) -> list[Ranked]:
    """Order candidates by a classifier's probability, highest first; there is no factor split, so `contrib` is empty."""
    probabilities = classifier_probabilities(candidates, profile, classifier)
    order = sorted(range(len(candidates)), key=lambda i: (-probabilities[i], i))
    return [Ranked(candidates[i].id, probabilities[i], probabilities[i], {}) for i in order]

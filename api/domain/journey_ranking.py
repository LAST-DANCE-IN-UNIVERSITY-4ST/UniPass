"""Pure journey-ranking logic: a multinomial-logit (discrete choice) model.

Does not import FastAPI or Pydantic (unipass-fastapi rule). Never reads or writes money: the fare arrives as an
already-computed integer VND amount used only as a feature, and the result is a score and a probability, never an
amount (ADR-0003, extended by .vibe/UNI-91 Q34).
Entitlement types of the passenger change how much a minute of waiting, a minute of walking and a transfer weigh (SPECS 1.56, Q58):
the weight of a factor is the common weight plus the weight set of each entitlement the passenger holds.
Source: docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md §5.2; .vibe/UNI-91/SPECS.md 1.22, 1.23, 1.56.
"""

from __future__ import annotations

import math
from dataclasses import dataclass, field

from .scoring import ModelNotLoadedError

FEATURE_NAMES = ("in_vehicle", "wait", "walk", "transfer", "cost")
# The factors an entitlement can adjust: effort factors, not the fare (the fare already has a weight per profile, SPECS Q58).
ENTITLEMENT_FACTORS = ("wait", "walk", "transfer")
# The seven codes of tblEntitlementType (docs/database/03-passenger-identity-entitlement.md §4.4).
ENTITLEMENT_CODES = (
    "FREE_ELDERLY",
    "FREE_CHILD_UNDER6",
    "FREE_DISABLED",
    "FREE_MERIT",
    "FREE_POOR",
    "PRIORITY_STUDENT",
    "PRIORITY_IZ_WORKER",
)

# SPECS Q13: the fare weight is x0.5 for the fastest priority, x2 for the saver priority, x1.5 on a low wallet.
PRIORITY_COST_MULTIPLIER = {"FASTEST": 0.5, "BALANCED": 1.0, "SAVER": 2.0}
LOW_WALLET_COST_MULTIPLIER = 1.5


@dataclass(frozen=True)
class Betas:
    """Disutility weights, all not negative: per minute on the vehicle, waiting, walking, per transfer, per 1,000 VND.

    `deltas` maps an entitlement code to the extra weight of wait, walk and transfer for a passenger who holds it (SPECS 1.56).
    """

    in_vehicle: float
    wait: float
    walk: float
    transfer: float
    cost: float
    deltas: dict = field(default_factory=dict, compare=False)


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
    entitlements: tuple[str, ...] = ()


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


def effective_weight(betas: Betas, factor: str, profile: Profile) -> float:
    """The weight of `factor` for this passenger: the common weight plus the delta of every entitlement held, never below zero."""
    weight = getattr(betas, factor)
    if factor in ENTITLEMENT_FACTORS:
        for code in profile.entitlements:
            weight += betas.deltas.get(code, {}).get(factor, 0.0)
    return max(weight, 0.0)


def contributions(candidate: Candidate, betas: Betas, profile: Profile) -> dict:
    """Each term of the utility, not positive; their sum is the utility (SPECS 1.26)."""
    return {
        "in_vehicle": -betas.in_vehicle * candidate.in_vehicle_min,
        "wait": -effective_weight(betas, "wait", profile) * candidate.wait_min,
        "walk": -effective_weight(betas, "walk", profile) * candidate.walk_min,
        "transfer": -effective_weight(betas, "transfer", profile) * candidate.transfers,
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

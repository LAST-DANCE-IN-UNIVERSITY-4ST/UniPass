"""Offline comparison of journey rankers on the same samples (SPECS 1.29, 1.40).

Rankers: always the fastest, always the cheapest, the hand-set weights of SPECS Q13, and the trained model, whatever its
algorithm. A trained model is passed as a `scorer`: a function from a sample to the probability of each candidate.
Metrics against the candidate the passenger chose: Top-1 hit rate, MRR, NDCG@3. Sensitivity: the hidden weights of one group
of factors move by 30 percent and the same trained model is scored again (only for samples whose persona is a simulated one).
Source: docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md §10.3.
"""

from __future__ import annotations

import math
from collections.abc import Callable
from dataclasses import replace

import numpy as np

from application.journey_dataset import PERSONAS, Sample, persona_of, rechoose
from domain.journey_ranking import Betas, rank

Scorer = Callable[[Sample], list[float]]

# SPECS Q13: minutes 1, 2, 2, 15 and 3.891 per 1,000 VND (1 minute = 257 VND), as the Java rule scores a journey.
HAND_BETAS = Betas(in_vehicle=1.0, wait=2.0, walk=2.0, transfer=15.0, cost=3.891)
SENSITIVITY_GROUPS = ("time", "transfer", "cost")
SENSITIVITY_FACTORS = (0.7, 1.3)
SENSITIVITY_SEED = 7


def logit_scorer(betas: Betas) -> Scorer:
    """Probabilities of the multinomial logit with the given weights."""

    def score(sample: Sample) -> list[float]:
        by_id = {r.id: r.probability for r in rank(sample.candidates, sample.profile, betas)}
        return [by_id[c.id] for c in sample.candidates]

    return score


def order_by_scorer(scorer: Scorer):
    def order(sample: Sample) -> list[int]:
        probabilities = scorer(sample)
        return sorted(range(len(probabilities)), key=lambda i: (-probabilities[i], i))

    return order


def order_fastest(sample: Sample) -> list[int]:
    keys = [(c.in_vehicle_min + c.wait_min + c.walk_min, i) for i, c in enumerate(sample.candidates)]
    return [i for _, i in sorted(keys)]


def order_cheapest(sample: Sample) -> list[int]:
    keys = [(c.fare_vnd, c.in_vehicle_min + c.wait_min + c.walk_min, i) for i, c in enumerate(sample.candidates)]
    return [k[2] for k in sorted(keys)]


def metrics(samples: list[Sample], order) -> dict:
    top1 = mrr = ndcg = 0.0
    for s in samples:
        position = order(s).index(s.chosen) + 1
        top1 += position == 1
        mrr += 1.0 / position
        ndcg += 1.0 / math.log2(position + 1) if position <= 3 else 0.0
    n = len(samples)
    return {"top1": top1 / n, "mrr": mrr / n, "ndcg3": ndcg / n}


def compare(samples: list[Sample], learned: Scorer) -> dict:
    return {
        "alwaysFastest": metrics(samples, order_fastest),
        "alwaysCheapest": metrics(samples, order_cheapest),
        "handWeights": metrics(samples, order_by_scorer(logit_scorer(HAND_BETAS))),
        "learnedModel": metrics(samples, order_by_scorer(learned)),
    }


def mean_log_likelihood(samples: list[Sample], scorer: Scorer) -> float:
    """Average log-probability the model gives to the chosen candidate; higher is better."""
    total = 0.0
    for s in samples:
        total += float(np.log(max(scorer(s)[s.chosen], 1e-9)))
    return total / len(samples)


def _scaled(betas: Betas, group: str, factor: float) -> Betas:
    if group == "time":
        return replace(betas, in_vehicle=betas.in_vehicle * factor, wait=betas.wait * factor, walk=betas.walk * factor)
    return replace(betas, **{group: getattr(betas, group) * factor})


def sensitivity(samples: list[Sample], learned: Scorer, simulated: bool = True) -> dict:
    """The trained model against the baselines when the hidden weights of one factor group move by 30 percent.

    Only meaningful for a simulated dataset whose every sample matches a persona; real and uploaded data have no hidden weights, so they get none.
    """
    if not simulated or any(persona_of(s) is None for s in samples):
        return {}
    result = {}
    for group in SENSITIVITY_GROUPS:
        for factor in SENSITIVITY_FACTORS:
            shifted = {name: _scaled(p.betas, group, factor) for name, p in PERSONAS.items()}
            result[f"{group} x{factor}"] = compare(rechoose(samples, SENSITIVITY_SEED, shifted), learned)
    return result

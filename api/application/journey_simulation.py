"""Maximum-likelihood fitting of the journey-ranking weights (offline only, never in the request path).

The samples come from application/journey_dataset.py or from the queries Spring Boot sends for training. Works on any object with
`candidates`, `profile` and `chosen`. Fares are features copied from the server; nothing here computes a fare.
Besides the five common weights, an entitlement type held by at least MIN_QUERIES_PER_ENTITLEMENT queries gets an extra weight for
wait, walk and transfer (SPECS 1.56, Q58); the extra weights are shrunk toward zero by an L2 penalty, and an entitlement with fewer
queries keeps zero.
Source: docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md §5.2; .vibe/UNI-91 SPECS 1.22, 1.29, 1.56.
"""

from __future__ import annotations

import numpy as np

from domain.journey_ranking import (
    ENTITLEMENT_CODES,
    ENTITLEMENT_FACTORS,
    Betas,
    Candidate,
    Profile,
    cost_multiplier,
    utility,
)

MIN_QUERIES_PER_ENTITLEMENT = 30  # SPECS Q58: below this an entitlement keeps a zero extra weight.
L2_DELTA = 2.0  # SPECS Q58: shrinks the extra weights toward zero so a thin entitlement does not overfit.
# The minutes of waiting grow with the number of transfers in the candidates (correlation about 0.97), so the data alone cannot
# split the two weights and a free fit can make one of them negative. The five common weights are pulled toward the hand weights
# of SPECS Q13 (1, 2, 2, 15 and 3.891 per 1,000 VND) at the scale of PRIOR_SCALE; only the direction the data cannot tell is affected.
PRIOR = (1.0, 2.0, 2.0, 15.0, 3.891)
PRIOR_SCALE = 0.05
L2_BASE = 30.0
BASE_SIZE = 5


def active_entitlements(samples: list) -> list[str]:
    """The entitlement codes held by at least MIN_QUERIES_PER_ENTITLEMENT queries, in a fixed order."""
    counts = {code: 0 for code in ENTITLEMENT_CODES}
    for s in samples:
        for code in set(s.profile.entitlements):
            if code in counts:
                counts[code] += 1
    return [code for code in ENTITLEMENT_CODES if counts[code] >= MIN_QUERIES_PER_ENTITLEMENT]


def _design(candidate: Candidate, profile: Profile, active: list[str]) -> np.ndarray:
    """Features whose negative dot product with the weights is the utility: five common ones, then wait, walk, transfer per entitlement."""
    base = [
        candidate.in_vehicle_min,
        candidate.wait_min,
        candidate.walk_min,
        candidate.transfers,
        cost_multiplier(profile) * candidate.fare_vnd / 1000.0,
    ]
    attributes = {"wait": candidate.wait_min, "walk": candidate.walk_min, "transfer": candidate.transfers}
    extra = []
    for code in active:
        held = code in profile.entitlements
        extra.extend(attributes[f] if held else 0.0 for f in ENTITLEMENT_FACTORS)
    return np.array(base + extra, dtype=float)


def _betas_of(beta: np.ndarray, active: list[str]) -> Betas:
    """The weight vector as a Betas: the five common weights and the extra weights of each active entitlement."""
    deltas = {
        code: {f: float(beta[BASE_SIZE + len(ENTITLEMENT_FACTORS) * i + j]) for j, f in enumerate(ENTITLEMENT_FACTORS)}
        for i, code in enumerate(active)
    }
    return Betas(*[float(b) for b in beta[:BASE_SIZE]], deltas=deltas)


def fit_betas(
    samples: list,
    iterations: int = 50,
    trace: list | None = None,
    test_samples: list | None = None,
    initial_betas: tuple[float, ...] | None = None,
    l2_base: float = L2_BASE,
    l2_delta: float = L2_DELTA,
) -> Betas:
    """Maximum-likelihood weights of the conditional logit, by Newton steps (the log-likelihood is concave, the L2 penalty keeps it so).

    When `trace` is a list, one point per step is appended: the mean log-likelihood of the training queries (and of `test_samples` when
    given) with the weights after that step, and the largest change of any weight. Iteration 0 is the start. SPECS 1.62.

    `initial_betas` is the start and the pull of the five common weights (default: PRIOR x PRIOR_SCALE); `l2_base` and `l2_delta` are how
    hard the common and the per-entitlement weights are pulled (SPECS 1.63, Q82).
    """
    active = active_entitlements(samples)
    size = BASE_SIZE + len(ENTITLEMENT_FACTORS) * len(active)
    start = np.array(PRIOR) * PRIOR_SCALE if initial_betas is None else np.array(initial_betas, dtype=float)
    target = np.concatenate([start, np.zeros(size - BASE_SIZE)])
    beta = target.copy()
    designs = [np.array([_design(c, s.profile, active) for c in s.candidates]) for s in samples]
    penalty = np.full(size, l2_delta)
    penalty[:BASE_SIZE] = l2_base
    if trace is not None:
        trace.append(_trace_point(0, beta, active, samples, test_samples, 0.0))
    for k in range(1, iterations + 1):
        gradient = np.zeros(size)
        hessian = np.zeros((size, size))
        for x, s in zip(designs, samples):
            u = -(x @ beta)
            p = np.exp(u - u.max())
            p /= p.sum()
            mean = p @ x
            gradient += -x[s.chosen] + mean
            centred = x - mean
            hessian -= (centred * p[:, None]).T @ centred
        gradient -= penalty * (beta - target)
        hessian -= np.diag(penalty) + 1e-6 * np.eye(size)
        step = np.linalg.solve(hessian, gradient)
        beta = beta - step
        largest = float(np.max(np.abs(step)))
        if trace is not None:
            trace.append(_trace_point(k, beta, active, samples, test_samples, largest))
        if largest < 1e-9:
            break
    return _betas_of(beta, active)


def _trace_point(iteration: int, beta: np.ndarray, active: list[str], samples: list, test_samples: list | None, largest: float) -> dict:
    """One point of the convergence curve: log-likelihoods with the weights after `iteration` steps."""
    betas = _betas_of(beta, active)
    return {
        "iteration": iteration,
        "trainLogLikelihood": mean_log_likelihood(samples, betas),
        "testLogLikelihood": mean_log_likelihood(test_samples, betas) if test_samples else None,
        "maxStep": largest,
    }


def mean_log_likelihood(samples: list, betas: Betas) -> float:
    """Average log-probability the model gives to the chosen candidate; higher is better."""
    total = 0.0
    for s in samples:
        u = np.array([utility(c, betas, s.profile) for c in s.candidates])
        u = u - u.max()
        total += float(u[s.chosen] - np.log(np.exp(u).sum()))
    return total / len(samples)

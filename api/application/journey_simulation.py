"""Maximum-likelihood fitting of the journey-ranking weights (offline only, never in the request path).

The samples come from application/journey_dataset.py: real candidates, simulated choices (.vibe/UNI-91 Q37). Works on any
object with `candidates`, `profile` and `chosen`. Fares are features copied from the server; nothing here computes a fare.
Source: docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md §5.2; .vibe/UNI-91 SPECS 1.22, 1.29.
"""

from __future__ import annotations

import numpy as np

from domain.journey_ranking import Betas, Candidate, Profile, cost_multiplier, utility


def _design(candidate: Candidate, profile: Profile) -> np.ndarray:
    """Features whose negative dot product with the weights is the utility."""
    return np.array(
        [
            candidate.in_vehicle_min,
            candidate.wait_min,
            candidate.walk_min,
            candidate.transfers,
            cost_multiplier(profile) * candidate.fare_vnd / 1000.0,
        ],
        dtype=float,
    )


def fit_betas(samples: list, iterations: int = 50) -> Betas:
    """Maximum-likelihood weights of the conditional logit, by Newton steps (the log-likelihood is concave)."""
    beta = np.full(5, 0.1)
    designs = [np.array([_design(c, s.profile) for c in s.candidates]) for s in samples]
    for _ in range(iterations):
        gradient = np.zeros(5)
        hessian = np.zeros((5, 5))
        for x, s in zip(designs, samples):
            u = -(x @ beta)
            p = np.exp(u - u.max())
            p /= p.sum()
            mean = p @ x
            gradient += -x[s.chosen] + mean
            centred = x - mean
            hessian -= (centred * p[:, None]).T @ centred
        hessian -= 1e-6 * np.eye(5)
        step = np.linalg.solve(hessian, gradient)
        beta = beta - step
        if np.max(np.abs(step)) < 1e-9:
            break
    return Betas(*[float(b) for b in beta])


def mean_log_likelihood(samples: list, betas: Betas) -> float:
    """Average log-probability the model gives to the chosen candidate; higher is better."""
    total = 0.0
    for s in samples:
        u = np.array([utility(c, betas, s.profile) for c in s.candidates])
        u = u - u.max()
        total += float(u[s.chosen] - np.log(np.exp(u).sum()))
    return total / len(samples)

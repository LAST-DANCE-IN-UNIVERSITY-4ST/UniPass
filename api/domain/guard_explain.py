"""Reasons for an alert: which features are far from the normal cards (UNI-97 SPECS Q11 a). Pure, no FastAPI import.

A continuous feature uses the robust z-score z = 0.6745 * (x - median) / MAD (Iglewicz and Hoaglin 1993). A count feature (mostly 0 or 1,
so MAD = 0) is compared with the 99th percentile of the normal cards instead of dividing by zero. Source: docs de-xuat §3.7.
"""

from __future__ import annotations

import numpy as np

from domain.guard_features import CONTINUOUS_FEATURES, FEATURE_ORDER

Z_FLAG = 3.5  # Iglewicz and Hoaglin


def robust_z(x: float, median: float, mad: float) -> float | None:
    """0.6745 * (x - median) / MAD, or None when MAD is 0 (the formula is undefined)."""
    if mad == 0:
        return None
    return 0.6745 * (x - median) / mad


def normal_profile(normal_matrix: list[list[float]]) -> dict:
    """Median, MAD and 99th percentile of each feature over the normal reference cards."""
    data = np.asarray(normal_matrix, dtype=float)
    profile = {}
    for column, name in enumerate(FEATURE_ORDER):
        values = data[:, column]
        median = float(np.median(values))
        profile[name] = {
            "median": median,
            "mad": float(np.median(np.abs(values - median))),
            "p99": float(np.percentile(values, 99)),
        }
    return profile


def reasons(vector: list[float], profile: dict, limit: int = 3) -> list[dict]:
    """The strongest reasons, most extreme first. Continuous features need |z| above 3.5; count features need a value above the p99."""
    found = []
    for value, name in zip(vector, FEATURE_ORDER):
        stats = profile[name]
        if name in CONTINUOUS_FEATURES:
            z = robust_z(value, stats["median"], stats["mad"])
            # A calm default (no pair of taps) never counts as a reason; a very small time gap is the unusual direction.
            if z is not None and abs(z) > Z_FLAG and _is_unusual_direction(name, z):
                found.append({"feature": name, "kind": "z", "value": value, "z": z, "strength": abs(z)})
        elif value > stats["p99"] and value > 0:
            found.append({"feature": name, "kind": "p99", "value": value, "p99": stats["p99"], "strength": value - stats["p99"]})
    found.sort(key=lambda reason: -reason["strength"])
    return [{k: v for k, v in reason.items() if k != "strength"} for reason in found[:limit]]


def _is_unusual_direction(name: str, z: float) -> bool:
    """A high speed is unusual; a very short gap between taps (negative z) is unusual; the opposite directions are not."""
    if name == "max_implied_speed_kmh":
        return z > 0
    return z < 0


def permutation_importance(score_fn, matrix: list[list[float]], labels: list[int], seed: int = 42) -> dict[str, float]:
    """Global importance of each feature: the fall of Average Precision when that column is shuffled (bigger fall, more important).

    Importance_j = baseline - score after shuffling column j. Source: docs de-xuat §3.7, scikit-learn permutation_importance idea.
    """
    from domain.guard_evaluation import average_precision, rank_labels

    rng = np.random.default_rng(seed)
    data = np.asarray(matrix, dtype=float)
    baseline = average_precision(rank_labels(labels, score_fn(data.tolist())))
    importance = {}
    for column, name in enumerate(FEATURE_ORDER):
        shuffled = data.copy()
        shuffled[:, column] = rng.permutation(shuffled[:, column])
        importance[name] = baseline - average_precision(rank_labels(labels, score_fn(shuffled.tolist())))
    return importance

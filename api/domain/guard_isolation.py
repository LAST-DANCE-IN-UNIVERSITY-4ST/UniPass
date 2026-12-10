"""Isolation Forest scored as a percentile of a fixed reference group (UNI-97 SPECS Q7). No FastAPI import.

The raw score is the opposite of scikit-learn's score_samples, so a bigger number is stranger. The risk score is the share of the
reference group whose raw score is lower: 0.75 means the card is stranger than 75% of the reference cards. It is a rank, not a
probability of fraud. Source: Liu, Ting, Zhou, IEEE ICDM 2008; scikit-learn 1.6 IsolationForest; docs de-xuat §3.3.
"""

from __future__ import annotations

import numpy as np
from sklearn.ensemble import IsolationForest

N_ESTIMATORS = 100
MAX_SAMPLES = 256


def train_isolation(matrix: list[list[float]], seed: int = 42) -> IsolationForest:
    """100 trees, 256 samples each, as in the original paper; fixed seed."""
    forest = IsolationForest(n_estimators=N_ESTIMATORS, max_samples=min(MAX_SAMPLES, len(matrix)), random_state=seed)
    forest.fit(np.asarray(matrix, dtype=float))
    return forest


def raw_scores(forest: IsolationForest, matrix: list[list[float]]) -> list[float]:
    """Raw anomaly scores, bigger is stranger (the opposite of score_samples)."""
    return [float(v) for v in -forest.score_samples(np.asarray(matrix, dtype=float))]


def percentile_rank(reference_sorted: list[float], value: float) -> float:
    """Share of the reference raw scores that are lower than value; reference_sorted must be ascending and not empty."""
    position = int(np.searchsorted(np.asarray(reference_sorted, dtype=float), value, side="left"))
    return position / len(reference_sorted)


def percentile_scores(forest: IsolationForest, reference_sorted: list[float], matrix: list[list[float]]) -> list[float]:
    """Risk score in [0, 1] for each row: the percentile of its raw score in the reference group."""
    return [percentile_rank(reference_sorted, value) for value in raw_scores(forest, matrix)]

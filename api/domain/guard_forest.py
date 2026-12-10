"""Random Forest for the cards staff have labelled (UNI-97 SPECS Q13 c). No FastAPI import.

class_weight="balanced" gives each class the weight n / (k * n_class), so the rare fraud class counts more. The score is the average
probability of the trees and is NOT calibrated, so it is called a score, not a probability of fraud (SPECS Q7).
Source: Breiman, Machine Learning 2001; docs de-xuat §3.4.
"""

from __future__ import annotations

import numpy as np
from sklearn.ensemble import RandomForestClassifier

N_ESTIMATORS = 100


def class_weight(n_samples: int, n_classes: int, n_in_class: int) -> float:
    """w_c = n / (k * n_c). Source: docs de-xuat §3.4."""
    return n_samples / (n_classes * n_in_class)


def train_forest(matrix: list[list[float]], labels: list[int], seed: int = 42) -> RandomForestClassifier:
    """100 trees with balanced class weights; needs both classes in the labels."""
    if len(set(labels)) < 2:
        raise ValueError("the labels must contain both classes (0 and 1)")
    forest = RandomForestClassifier(
        n_estimators=N_ESTIMATORS, class_weight="balanced", random_state=seed, min_samples_leaf=2
    )
    forest.fit(np.asarray(matrix, dtype=float), np.asarray(labels, dtype=int))
    return forest


def forest_scores(forest: RandomForestClassifier, matrix: list[list[float]]) -> list[float]:
    """Average fraud probability of the trees for each row, in [0, 1]."""
    return [float(v) for v in forest.predict_proba(np.asarray(matrix, dtype=float))[:, 1]]

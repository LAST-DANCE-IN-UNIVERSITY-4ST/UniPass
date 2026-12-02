"""Stratified 70/15/15 split (train, validation, test) and stratified k-fold inside the training part (UNI-97 SPECS Q12, Q46). Pure, seeded.

One row is one card, so a split of rows is a split of cards: no card is in two parts.
Source: .vibe/UNI-97/SPECS.md Q12, Q46 (70/15/15 stratified by label, 5-fold stratified inside the training part, seed 42);
Kohavi, IJCAI 1995 (stratified cross-validation).
"""

from __future__ import annotations

import numpy as np


def stratified_split(labels: list[int], test_percent: int = 40, seed: int = 42) -> tuple[list[int], list[int]]:
    """Indices of the training part and the test part; each label keeps the same share in both (3000 + 90 gives 1854 and 1236)."""
    rng = np.random.default_rng(seed)
    train: list[int] = []
    test: list[int] = []
    for label in sorted(set(labels)):
        indices = [i for i, y in enumerate(labels) if y == label]
        rng.shuffle(indices)
        n_test = (len(indices) * test_percent + 50) // 100  # round half up in integers
        test.extend(indices[:n_test])
        train.extend(indices[n_test:])
    return sorted(train), sorted(test)


def stratified_three_way_split(labels: list[int], validation_percent: int = 15, test_percent: int = 15,
                               seed: int = 42) -> tuple[list[int], list[int], list[int]]:
    """Indices of the training, validation and test parts; each label keeps the same share in all three.

    The validation part chooses the threshold, the test part only measures (scikit-learn: never tune the threshold on the data that measures it).
    """
    rng = np.random.default_rng(seed)
    train: list[int] = []
    validation: list[int] = []
    test: list[int] = []
    for label in sorted(set(labels)):
        indices = [i for i, y in enumerate(labels) if y == label]
        rng.shuffle(indices)
        n_validation = (len(indices) * validation_percent + 50) // 100
        n_test = (len(indices) * test_percent + 50) // 100
        validation.extend(indices[:n_validation])
        test.extend(indices[n_validation:n_validation + n_test])
        train.extend(indices[n_validation + n_test:])
    return sorted(train), sorted(validation), sorted(test)


def stratified_folds(labels: list[int], n_folds: int = 5, seed: int = 42) -> list[list[int]]:
    """n_folds disjoint index lists that together cover every index; each label is spread evenly over the folds."""
    rng = np.random.default_rng(seed)
    folds: list[list[int]] = [[] for _ in range(n_folds)]
    for label in sorted(set(labels)):
        indices = [i for i, y in enumerate(labels) if y == label]
        rng.shuffle(indices)
        for position, index in enumerate(indices):
            folds[position % n_folds].append(index)
    return [sorted(fold) for fold in folds]

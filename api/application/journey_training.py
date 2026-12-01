"""Trains a journey-ranking model on a chosen dataset with a chosen algorithm and saves it as a new version.

Splits 80/20 by query (never by row), fits the weights or a classifier, scores four rankers and the sensitivity run, and writes
a new version (card plus model). It does not change the version in service, except when none is in service yet (SPECS 1.40, Q47).
Algorithms: LOGIT (the multinomial logit, with a factor split), DECISION_TREE, RANDOM_FOREST, GRADIENT_BOOSTING (scikit-learn).
Source: .vibe/UNI-91 SPECS 1.29, 1.40 to 1.42, Q43, Q46, Q47.
"""

from __future__ import annotations

from dataclasses import asdict
from datetime import datetime, timezone

import numpy as np
from sklearn.ensemble import GradientBoostingClassifier, RandomForestClassifier
from sklearn.tree import DecisionTreeClassifier

from application.journey_dataset import MIN_QUERIES, group_counts
from application.journey_datasets import SOURCE_UPLOADED, get_card, load_samples
from application.journey_evaluation import Scorer, compare, logit_scorer, mean_log_likelihood, sensitivity
from application.journey_model_store import (
    ALGORITHMS,
    MODEL_CODES,
    activate_version,
    active_version_id,
    next_version_no,
    save_version,
)
from application.journey_simulation import fit_betas
from domain.journey_ranking import CLASSIFIER_FEATURE_NAMES, Betas, classifier_features, classifier_probabilities

SPLIT_SEED = 42
MIN_TRAINING_QUERIES = 10
SIMULATED_SOURCE = "SIMULATED_ON_REAL_NETWORK"


def split_by_query(samples: list, seed: int = SPLIT_SEED) -> tuple[list, list]:
    """80 percent of the queries to train, 20 percent to evaluate; all rows of one query stay in one set."""
    order = np.random.default_rng(seed).permutation(len(samples))
    cut = int(len(samples) * 0.8)
    return [samples[i] for i in order[:cut]], [samples[i] for i in order[cut:]]


def beta_meaning(b: Betas) -> dict:
    """What each weight means in minutes on the vehicle: one transfer, one wait or walk minute, 1,000 VND."""
    return {
        "transferInVehicleMin": b.transfer / b.in_vehicle,
        "waitMinInVehicleMin": b.wait / b.in_vehicle,
        "walkMinInVehicleMin": b.walk / b.in_vehicle,
        "thousandVndInVehicleMin": b.cost / b.in_vehicle,
    }


def _new_classifier(algorithm: str):
    if algorithm == "DECISION_TREE":
        return DecisionTreeClassifier(max_depth=5, min_samples_leaf=5, random_state=SPLIT_SEED)
    if algorithm == "RANDOM_FOREST":
        return RandomForestClassifier(n_estimators=100, max_depth=6, min_samples_leaf=3, random_state=SPLIT_SEED, n_jobs=1)
    return GradientBoostingClassifier(n_estimators=100, max_depth=3, random_state=SPLIT_SEED)


def _fit_classifier(algorithm: str, train: list):
    rows: list[list[float]] = []
    labels: list[int] = []
    for s in train:
        rows.extend(classifier_features(s.candidates, s.profile))
        labels.extend(1 if i == s.chosen else 0 for i in range(len(s.candidates)))
    return _new_classifier(algorithm).fit(rows, labels)


def train(data_dir: str, models_dir: str, dataset_id: str, algorithm: str) -> dict:
    """Trains `algorithm` on `dataset_id`, saves it as a new version and returns its card (with `active`)."""
    if algorithm not in ALGORITHMS:
        raise ValueError(f"thuật toán phải là một trong {', '.join(ALGORITHMS)}")
    dataset = get_card(data_dir, dataset_id)
    samples = load_samples(data_dir, dataset_id)
    if len(samples) < MIN_TRAINING_QUERIES:
        raise ValueError(f"cần ít nhất {MIN_TRAINING_QUERIES} truy vấn để huấn luyện, tập này có {len(samples)}")
    version_no = next_version_no(models_dir)  # raises LimitReachedError at 20 versions (Q46)

    train_set, test_set = split_by_query(samples)
    betas: Betas | None = None
    classifier = None
    importance: dict[str, float] = {}
    if algorithm == "LOGIT":
        betas = fit_betas(train_set)
        scorer: Scorer = logit_scorer(betas)
    else:
        classifier = _fit_classifier(algorithm, train_set)
        scorer = lambda s: classifier_probabilities(s.candidates, s.profile, classifier)  # noqa: E731
        importance = {n: round(float(v), 4) for n, v in zip(CLASSIFIER_FEATURE_NAMES, classifier.feature_importances_)}

    enough = len(samples) >= MIN_QUERIES
    uploaded = dataset["source"] == SOURCE_UPLOADED
    version_id = f"v{version_no:03d}-{algorithm.lower().replace('_', '-')}"
    card = {
        "versionId": version_id,
        "versionNo": version_no,
        "modelCode": MODEL_CODES[algorithm],
        "modelVersion": f"v{version_no}",
        "algorithm": algorithm,
        "datasetId": dataset_id,
        "datasetName": dataset["name"],
        "trainedAt": datetime.now(timezone.utc).isoformat(),
        "dataSource": "UPLOADED" if uploaded else SIMULATED_SOURCE,
        "nQueries": len(samples),
        "nTrain": len(train_set),
        "nTest": len(test_set),
        "groupCounts": group_counts(samples),
        "enoughData": enough,
        "warning": None if enough else f"Dữ liệu chưa đủ: {len(samples)} truy vấn, cần ít nhất {MIN_QUERIES}.",
        "contribAvailable": betas is not None,
        "betas": asdict(betas) if betas else {},
        "betaMeaning": beta_meaning(betas) if betas else {},
        "importance": importance,
        "testMeanLogLikelihood": mean_log_likelihood(test_set, scorer),
        "metrics": compare(test_set, scorer),
        "sensitivity": sensitivity(test_set, scorer),
        "note": (
            "Tập do quản trị viên tải lên: nhãn có thể là hành vi thật hoặc mô phỏng, hệ thống không biết."
            if uploaded
            else "Nhãn do khách ảo chọn (mô phỏng trên mạng lưới thật), không phải hành vi thật. "
            "Kết quả chỉ chứng minh phương pháp ước lượng và lợi thế so với các cách sắp xếp đơn giản."
        ),
    }
    save_version(models_dir, card, betas, classifier)
    if active_version_id(models_dir) is None:
        activate_version(models_dir, version_id)
    return {**card, "active": active_version_id(models_dir) == version_id}

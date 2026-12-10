"""Train and Retrain of the AI Guard model (UNI-97 SPECS Q12, Q13 c, Q14 a). Returns a card; never activates a version.

The 70/15/15 stratified split (train, validation, test; Q46) and the 5-fold stratified cross-validation inside the training part follow SPECS Q12. Isolation Forest is
trained without labels and scored as a percentile of the normal training cards; Random Forest learns from the labels. Retrain
keeps the algorithm and the config of the parent version, learns from the new rows and also scores the parent on the SAME new test part.
No database and no money here: the rows are numbers sent by Spring Boot.
"""

from __future__ import annotations

from datetime import datetime, timezone

from application import guard_model_store, guard_progress
from application.guard_errors import GuardTrainingDataError
from domain import guard_evaluation, guard_explain, guard_features, guard_forest, guard_isolation, guard_split

ALGORITHMS = ("ISOLATION_FOREST", "RANDOM_FOREST")
DEFAULT_SEED = 42
N_FOLDS = 5


def _score_function(algorithm: str, model, reference_sorted: list[float]):
    """A function from a matrix to risk scores for the given algorithm (percentile for Isolation Forest, probability for the forest)."""
    if algorithm == "ISOLATION_FOREST":
        return lambda matrix: guard_isolation.percentile_scores(model, reference_sorted, matrix)
    return lambda matrix: guard_forest.forest_scores(model, matrix)


def _fit(algorithm: str, matrix: list[list[float]], labels: list[int], seed: int) -> tuple[object, list[float]]:
    """(model, sorted reference raw scores). The reference is the normal cards of the training part; empty for the forest."""
    if algorithm == "ISOLATION_FOREST":
        model = guard_isolation.train_isolation(matrix, seed)
        normal = [row for row, label in zip(matrix, labels) if label == 0]
        reference = sorted(guard_isolation.raw_scores(model, normal or matrix))
        return model, reference
    return guard_forest.train_forest(matrix, labels, seed), []


def _cross_validation(algorithm: str, matrix: list[list[float]], labels: list[int], seed: int) -> list[float]:
    """Average Precision on each of the 5 stratified folds of the training part, training on the other four (a stability check)."""
    folds = guard_split.stratified_folds(labels, N_FOLDS, seed)
    values: list[float] = []
    for fold in folds:
        held = set(fold)
        train_idx = [i for i in range(len(labels)) if i not in held]
        if len({labels[i] for i in train_idx}) < 2 or not any(labels[i] == 1 for i in fold):
            continue
        model, reference = _fit(algorithm, [matrix[i] for i in train_idx], [labels[i] for i in train_idx], seed)
        scores = _score_function(algorithm, model, reference)([matrix[i] for i in fold])
        values.append(guard_evaluation.average_precision(guard_evaluation.rank_labels([labels[i] for i in fold], scores)))
    return values


def _prepare(rows: list[dict]) -> tuple[list[dict], list[list[float]], list[int]]:
    """The labelled rows, their matrix in feature order and their labels; raises when there are too few or one class only."""
    labelled = [row for row in rows if row.get("label") in (0, 1)]
    labels = [int(row["label"]) for row in labelled]
    if len(labelled) < 10 or len(set(labels)) < 2:
        raise GuardTrainingDataError("need at least 10 labelled rows with both classes (0 and 1)")
    return labelled, guard_features.to_matrix([row["features"] for row in labelled]), labels


def _train(models_dir: str, rows: list[dict], algorithm: str, config: dict, seed: int, train_type: str,
           parent_card: dict | None, parent_bundle: dict | None) -> dict:
    """Shared body of train and retrain: split, fit, evaluate against the rules, cross-validate, save the version."""
    guard_progress.start()
    labelled, matrix, labels = _prepare(rows)
    guard_progress.advance("SPLIT")
    train_idx, validation_idx, test_idx = guard_split.stratified_three_way_split(labels, 15, 15, seed)
    train_x, train_y = [matrix[i] for i in train_idx], [labels[i] for i in train_idx]
    validation_x, validation_y = [matrix[i] for i in validation_idx], [labels[i] for i in validation_idx]
    test_x, test_y = [matrix[i] for i in test_idx], [labels[i] for i in test_idx]
    test_groups = [labelled[i].get("group") for i in test_idx]
    if min(len(set(train_y)), len(set(validation_y)), len(set(test_y))) < 2:
        raise GuardTrainingDataError("the training, validation and test parts each need both classes")

    guard_progress.advance("FIT")
    model, reference = _fit(algorithm, train_x, train_y, seed)
    score = _score_function(algorithm, model, reference)
    test_scores = score(test_x)
    k, c_fn, c_fp = int(config["k"]), int(config["cFn"]), int(config["cFp"])
    guard_progress.advance("THRESHOLD")
    tau_star, _ = guard_evaluation.best_threshold(validation_y, score(validation_x), c_fn, c_fp)
    guard_progress.advance("EVALUATE")
    metrics = guard_evaluation.evaluate_scores(test_y, test_scores, k, c_fn, c_fp, tau_star)
    metrics["thresholdSource"] = "VALIDATION"
    group_rates, group_ratio = guard_evaluation.group_alert_ratio(test_groups, [s >= metrics["tauStar"] for s in test_scores])
    metrics["groupAlertRates"] = group_rates
    metrics["groupRatio"] = group_ratio

    full_test_rows = [dict(zip(guard_features.FEATURE_ORDER, vector)) for vector in test_x]
    baselines = {
        "speedRule": guard_evaluation.evaluate_rule(
            test_y, full_test_rows, lambda row: row["max_implied_speed_kmh"] > config["speedCeilingKmh"]),
        "shortGapRule": guard_evaluation.evaluate_rule(
            test_y, full_test_rows, lambda row: row["min_inter_tap_seconds"] < config["duplicateTapSeconds"]),
    }
    normal_train = [row for row, label in zip(train_x, train_y) if label == 0]
    guard_progress.advance("CROSS_VALIDATE")
    cross_validation = _cross_validation(algorithm, train_x, train_y, seed)
    guard_progress.advance("IMPORTANCE")
    importance = guard_explain.permutation_importance(score, test_x, test_y, seed)

    metrics_vs_parent = None
    if parent_bundle is not None:
        parent_score = _score_function(parent_card["algorithm"], parent_bundle["model"], parent_bundle["reference_sorted"])
        parent_tau, _ = guard_evaluation.best_threshold(validation_y, parent_score(validation_x), c_fn, c_fp)
        metrics_vs_parent = guard_evaluation.evaluate_scores(test_y, parent_score(test_x), k, c_fn, c_fp,
                                                             parent_tau)

    version_id = guard_model_store.next_version_id(models_dir, algorithm)
    bundle = {
        "algorithm": algorithm,
        "model": model,
        "reference_sorted": reference,
        "profile": guard_explain.normal_profile(normal_train),
        "feature_order": list(guard_features.FEATURE_ORDER),
    }
    card = {
        "versionId": version_id,
        "algorithm": algorithm,
        "scoreType": "PERCENTILE" if algorithm == "ISOLATION_FOREST" else "PROBABILITY",
        "trainType": train_type,
        "parentVersionId": parent_card["versionId"] if parent_card else None,
        "trainedAt": datetime.now(timezone.utc).isoformat(),
        "seed": seed,
        "config": config,
        "hyperparameters": (
            {"nEstimators": guard_isolation.N_ESTIMATORS, "maxSamples": guard_isolation.MAX_SAMPLES}
            if algorithm == "ISOLATION_FOREST"
            else {"nEstimators": guard_forest.N_ESTIMATORS, "classWeight": "balanced", "minSamplesLeaf": 2}
        ),
        "featureOrder": list(guard_features.FEATURE_ORDER),
        "counts": {
            "nTrain": len(train_y), "nValidation": len(validation_y), "nTest": len(test_y),
            "nFraudTrain": sum(train_y), "nFraudValidation": sum(validation_y), "nFraudTest": sum(test_y),
            "nReference": len(reference),
        },
        "metrics": metrics,
        "baselines": baselines,
        "metricsVsParent": metrics_vs_parent,
        "importance": importance,
        "crossValidationAveragePrecision": cross_validation,
    }
    guard_progress.advance("SAVE")
    return guard_model_store.save_version(models_dir, version_id, bundle, card)


def train_guard(models_dir: str, rows: list[dict], algorithm: str, config: dict, seed: int = DEFAULT_SEED) -> dict:
    """Trains a new version from scratch with a chosen algorithm and config (TRAIN)."""
    if algorithm not in ALGORITHMS:
        raise GuardTrainingDataError(f"unknown algorithm {algorithm}")
    return _train(models_dir, rows, algorithm, config, seed, "TRAIN", None, None)


def retrain_guard(models_dir: str, parent_version_id: str, rows: list[dict], seed: int = DEFAULT_SEED) -> dict:
    """Learns again with the algorithm and config of the parent version on new rows, and also scores the parent on the new test part (RETRAIN)."""
    bundle, parent_card = guard_model_store.load_bundle(models_dir, parent_version_id)
    return _train(models_dir, rows, parent_card["algorithm"], parent_card["config"], seed, "RETRAIN", parent_card, bundle)

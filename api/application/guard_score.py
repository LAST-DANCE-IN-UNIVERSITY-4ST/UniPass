"""Scores cards with one named AI Guard version (UNI-97 SPECS Q7, Q11 a). Reads a model file, never a database, never money."""

from __future__ import annotations

from application import guard_model_store
from domain import guard_explain, guard_features, guard_forest, guard_isolation


def score_guard(models_dir: str, version_id: str, rows: list[dict], expected_sha256: str | None = None) -> dict:
    """Risk score, raw score (Isolation Forest only) and reasons for each row; refuses a model file whose SHA-256 changed."""
    bundle, card = guard_model_store.load_bundle(models_dir, version_id, expected_sha256)
    matrix = guard_features.to_matrix([row["features"] for row in rows])
    model = bundle["model"]
    if card["algorithm"] == "ISOLATION_FOREST":
        raw = guard_isolation.raw_scores(model, matrix)
        scores = [guard_isolation.percentile_rank(bundle["reference_sorted"], value) for value in raw]
    else:
        raw = [None] * len(matrix)
        scores = guard_forest.forest_scores(model, matrix)
    results = [
        {
            "key": row["key"],
            "score": score,
            "rawScore": raw_score,
            "reasons": guard_explain.reasons(vector, bundle["profile"]),
        }
        for row, vector, score, raw_score in zip(rows, matrix, scores, raw)
    ]
    return {"versionId": version_id, "algorithm": card["algorithm"], "scoreType": card["scoreType"], "results": results}

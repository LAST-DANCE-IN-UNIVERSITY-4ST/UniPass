"""Quality numbers of a Guard model on the held-out test part (UNI-97 SPECS Q9, Q12, Q28 a). Pure Python, no FastAPI import.

Accuracy is reported only to show why it misleads on rare fraud; the headline numbers are Precision, Recall, F1, F2, PR-AUC,
Precision@k and the cost 5 * FN + 1 * FP. Source: docs de-xuat §3.5, §3.6; SPECS Q9.
"""

from __future__ import annotations

from typing import Callable


def confusion(labels: list[int], flagged: list[bool]) -> tuple[int, int, int, int]:
    """(TP, FP, FN, TN) of the flags against the true labels."""
    tp = sum(1 for y, f in zip(labels, flagged) if y == 1 and f)
    fp = sum(1 for y, f in zip(labels, flagged) if y == 0 and f)
    fn = sum(1 for y, f in zip(labels, flagged) if y == 1 and not f)
    tn = sum(1 for y, f in zip(labels, flagged) if y == 0 and not f)
    return tp, fp, fn, tn


def precision(tp: int, fp: int) -> float:
    """TP / (TP + FP); 0 when nothing was flagged."""
    return tp / (tp + fp) if tp + fp else 0.0


def recall(tp: int, fn: int) -> float:
    """TP / (TP + FN); 0 when there is no fraud."""
    return tp / (tp + fn) if tp + fn else 0.0


def f_beta(p: float, r: float, beta: float) -> float:
    """(1 + b^2) * P * R / (b^2 * P + R); 0 when both are 0. beta = 2 is F2, Recall counts double."""
    denominator = beta * beta * p + r
    return (1 + beta * beta) * p * r / denominator if denominator else 0.0


def evaluate_binary(labels: list[int], flagged: list[bool]) -> dict:
    """Confusion counts, Precision, Recall, F1, F2 and Accuracy of one set of flags."""
    tp, fp, fn, tn = confusion(labels, flagged)
    p, r = precision(tp, fp), recall(tp, fn)
    total = tp + fp + fn + tn
    return {
        "tp": tp, "fp": fp, "fn": fn, "tn": tn,
        "precision": p, "recall": r,
        "f1": f_beta(p, r, 1.0), "f2": f_beta(p, r, 2.0),
        "accuracy": (tp + tn) / total if total else 0.0,
    }


def cost(fn: int, fp: int, c_fn: int, c_fp: int) -> int:
    """Cost = c_FN * FN + c_FP * FP (integers). Source: docs de-xuat §3.6."""
    return c_fn * fn + c_fp * fp


def average_precision(labels_in_rank_order: list[int]) -> float:
    """AP = sum (R_n - R_(n-1)) * P_n over the true fraud cases, ranked by score from high to low. Source: Saito and Rehmsmeier 2015."""
    total_fraud = sum(labels_in_rank_order)
    if total_fraud == 0:
        return 0.0
    found = 0
    previous_recall = 0.0
    value = 0.0
    for position, label in enumerate(labels_in_rank_order, start=1):
        if label == 1:
            found += 1
            current_recall = found / total_fraud
            value += (current_recall - previous_recall) * (found / position)
            previous_recall = current_recall
    return value


def precision_at_k(labels_in_rank_order: list[int], k: int) -> float:
    """Share of true fraud in the k highest-scored cards (divides by k, or by the list length when it is shorter)."""
    top = labels_in_rank_order[:k]
    return sum(top) / len(top) if top else 0.0


def rank_labels(labels: list[int], scores: list[float]) -> list[int]:
    """Labels ordered by score from high to low; equal scores keep their input order."""
    order = sorted(range(len(scores)), key=lambda i: -scores[i])
    return [labels[i] for i in order]


def best_threshold(labels: list[int], scores: list[float], c_fn: int, c_fp: int) -> tuple[float, list[dict]]:
    """The threshold with the lowest cost (the highest one on a tie) and the curve of every candidate for the screen's slider.

    Candidates are the distinct scores; a card is flagged when its score is at or above the threshold.
    """
    curve = []
    for tau in sorted(set(scores)):
        flagged = [s >= tau for s in scores]
        tp, fp, fn, _ = confusion(labels, flagged)
        curve.append({
            "threshold": tau,
            "alerts": tp + fp,
            "precision": precision(tp, fp),
            "recall": recall(tp, fn),
            "cost": cost(fn, fp, c_fn, c_fp),
        })
    best = min(curve, key=lambda point: (point["cost"], -point["threshold"]))
    return best["threshold"], curve


def evaluate_scores(labels: list[int], scores: list[float], k: int, c_fn: int, c_fp: int, tau: float | None = None) -> dict:
    """All headline numbers for one model on the test part, plus PR-AUC and Precision@k.

    tau is the evaluation threshold chosen on OTHER data (D9b, Q43 a: scikit-learn says never tune the threshold on the data that
    measures it). When it is None the cheapest threshold of these same scores is used, which is optimistic.
    """
    cheapest, curve = best_threshold(labels, scores, c_fn, c_fp)
    tau = cheapest if tau is None else tau
    flagged = [s >= tau for s in scores]
    result = evaluate_binary(labels, flagged)
    ranked = rank_labels(labels, scores)
    result.update({
        "tauStar": tau,
        "cost": cost(result["fn"], result["fp"], c_fn, c_fp),
        "prAuc": average_precision(ranked),
        "precisionAtK": precision_at_k(ranked, k),
        "k": k,
        "curve": curve,
    })
    return result


def evaluate_rule(labels: list[int], rows: list[dict], rule: Callable[[dict], bool]) -> dict:
    """The same numbers for a plain rule (for the comparison table against the model)."""
    return evaluate_binary(labels, [rule(row) for row in rows])


def group_alert_ratio(groups: list[str | None], flagged: list[bool], min_group_size: int = 30) -> tuple[dict[str, float], float | None]:
    """Alert rate of each group (flagged cards over cards) and the largest rate divided by the smallest among groups of at least
    min_group_size cards; the ratio is None with fewer than two such groups (gate QG4 is then skipped) and infinite when a big group
    is never flagged while another is. Source: docs de-xuat §7.2 (QG4), SPECS Q9 (rho = 2)."""
    totals: dict[str, int] = {}
    hits: dict[str, int] = {}
    for group, flag in zip(groups, flagged):
        name = group or "NONE"
        totals[name] = totals.get(name, 0) + 1
        hits[name] = hits.get(name, 0) + (1 if flag else 0)
    rates = {name: hits[name] / totals[name] for name in totals}
    big = [rates[name] for name in totals if totals[name] >= min_group_size]
    if len(big) < 2:
        return rates, None
    low = min(big)
    return rates, (float("inf") if low == 0 and max(big) > 0 else (1.0 if max(big) == 0 else max(big) / low))

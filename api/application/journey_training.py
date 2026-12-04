"""Trains the LOGIT journey-ranking model on the queries the server sends. Keeps no state: it returns the card and the weights.

Splits 80/20 by query (never by row), fits the weights, scores four rankers and the sensitivity run, and returns the result. The
server stores the version and decides which one is in service (SPECS 1.54, 1.57, Q64, Q68). Only LOGIT exists (Q64).
Source: .vibe/UNI-91 SPECS 1.29, 1.54, 1.56, 1.57, Q43, Q58, Q64.
"""

from __future__ import annotations

import time
from dataclasses import asdict

import numpy as np

from application.journey_dataset import MIN_QUERIES, Sample, entitlement_counts, queries_to_samples
from application.journey_evaluation import compare, logit_scorer, mean_log_likelihood, sensitivity
from application.journey_simulation import L2_BASE, L2_DELTA, PRIOR, PRIOR_SCALE, fit_betas
from domain.journey_ranking import Betas

SPLIT_SEED = 42
MIN_TRAINING_QUERIES = 10
ALGORITHM = "LOGIT"
MODEL_CODE = "JOURNEY_RANK_MNL"
SIMULATED_SOURCES = ("BUILT_IN", "SIMULATED")


MIN_TRAIN_PERCENT = 50
MAX_TRAIN_PERCENT = 95
DEFAULT_TRAIN_PERCENT = 80
DEFAULT_MAX_ITERATIONS = 50
MIN_ITERATIONS = 10
DEFAULT_INITIAL_BETAS = tuple(float(v) * PRIOR_SCALE for v in PRIOR)  # the start and the pull of the five common weights
MAX_INITIAL_BETA = 10.0
MIN_L2_COMMON, MAX_L2_COMMON = 0.1, 1000.0
MIN_L2_ENTITLEMENT, MAX_L2_ENTITLEMENT = 0.1, 100.0
MAX_ITERATIONS = 100


def split_by_query(samples: list, seed: int = SPLIT_SEED, train_percent: int = DEFAULT_TRAIN_PERCENT) -> tuple[list, list]:
    """`train_percent` of the queries to train, the rest to evaluate (80/20 by default); all rows of one query stay in one set."""
    order = np.random.default_rng(seed).permutation(len(samples))
    cut = int(len(samples) * train_percent / 100)
    return [samples[i] for i in order[:cut]], [samples[i] for i in order[cut:]]


def beta_meaning(b: Betas) -> dict:
    """What each common weight means in minutes on the vehicle: one transfer, one wait or walk minute, 1,000 VND."""
    if b.in_vehicle <= 0:
        raise ValueError("Hệ số phút trên xe không dương, không quy được các hệ số ra phút trên xe")
    return {
        "transferInVehicleMin": b.transfer / b.in_vehicle,
        "waitMinInVehicleMin": b.wait / b.in_vehicle,
        "walkMinInVehicleMin": b.walk / b.in_vehicle,
        "thousandVndInVehicleMin": b.cost / b.in_vehicle,
    }


def betas_to_json(b: Betas) -> dict:
    """The weights as the server stores and sends them: the five common ones and the extra weights of each entitlement."""
    payload = asdict(b)
    payload["deltas"] = {code: dict(values) for code, values in b.deltas.items()}
    return payload


def train_from_rows(
    queries: list[dict],
    data_source: str,
    algorithm: str = ALGORITHM,
    train_percent: int = DEFAULT_TRAIN_PERCENT,
    max_iterations: int = DEFAULT_MAX_ITERATIONS,
    initial_betas: tuple[float, ...] | None = None,
    l2_common: float = L2_BASE,
    l2_entitlement: float = L2_DELTA,
) -> dict:
    """Trains LOGIT on `queries` (the JSON of samples_to_queries) and returns {card, model}; no file is written."""
    if algorithm != ALGORITHM:
        raise ValueError(f"thuật toán phải là {ALGORITHM}")
    if not MIN_TRAIN_PERCENT <= train_percent <= MAX_TRAIN_PERCENT:
        raise ValueError(f"tỉ lệ huấn luyện phải từ {MIN_TRAIN_PERCENT} đến {MAX_TRAIN_PERCENT}")
    if not MIN_ITERATIONS <= max_iterations <= MAX_ITERATIONS:
        raise ValueError(f"số vòng tối đa phải từ {MIN_ITERATIONS} đến {MAX_ITERATIONS}")
    start = DEFAULT_INITIAL_BETAS if initial_betas is None else tuple(float(v) for v in initial_betas)
    if len(start) != len(PRIOR) or not all(0.0 <= v <= MAX_INITIAL_BETA for v in start):
        raise ValueError(f"β₀ cần đúng {len(PRIOR)} số, mỗi số từ 0 đến {MAX_INITIAL_BETA:g}")
    if not MIN_L2_COMMON <= l2_common <= MAX_L2_COMMON:
        raise ValueError(f"sức kéo về β₀ phải từ {MIN_L2_COMMON:g} đến {MAX_L2_COMMON:g}")
    if not MIN_L2_ENTITLEMENT <= l2_entitlement <= MAX_L2_ENTITLEMENT:
        raise ValueError(f"sức kéo của hệ số theo loại đối tượng phải từ {MIN_L2_ENTITLEMENT:g} đến {MAX_L2_ENTITLEMENT:g}")
    samples: list[Sample] = queries_to_samples(queries)
    if len(samples) < MIN_TRAINING_QUERIES:
        raise ValueError(f"cần ít nhất {MIN_TRAINING_QUERIES} truy vấn để huấn luyện, tập này có {len(samples)}")
    train_set, test_set = split_by_query(samples, train_percent=train_percent)
    if not test_set:
        raise ValueError("tỉ lệ này không còn truy vấn nào để kiểm tra, hãy chọn tỉ lệ huấn luyện nhỏ hơn")
    started = time.perf_counter()
    trace: list[dict] = []
    betas = fit_betas(train_set, iterations=max_iterations, trace=trace, test_samples=test_set, initial_betas=start, l2_base=l2_common,
                      l2_delta=l2_entitlement)
    duration_ms = int((time.perf_counter() - started) * 1000)
    scorer = logit_scorer(betas)
    enough = len(samples) >= MIN_QUERIES
    simulated = data_source in SIMULATED_SOURCES
    card = {
        "algorithm": ALGORITHM,
        "modelCode": MODEL_CODE,
        "dataSource": "SIMULATED_ON_REAL_NETWORK" if simulated else data_source,
        "nQueries": len(samples),
        "nTrain": len(train_set),
        "nTest": len(test_set),
        "config": {"trainPercent": train_percent, "testPercent": 100 - train_percent, "maxIterations": max_iterations, "seed": SPLIT_SEED,
                   "initialBetas": list(start), "l2Common": l2_common, "l2Entitlement": l2_entitlement},
        "convergence": trace,
        "iterations": trace[-1]["iteration"],
        "converged": trace[-1]["maxStep"] < 1e-9,
        "fitMillis": duration_ms,
        "entitlementCounts": entitlement_counts(samples),
        "enoughData": enough,
        "warning": None if enough else f"Dữ liệu chưa đủ: {len(samples)} truy vấn, cần ít nhất {MIN_QUERIES}.",
        "contribAvailable": True,
        "betas": {k: v for k, v in betas_to_json(betas).items() if k != "deltas"},
        "deltas": betas_to_json(betas)["deltas"],
        "betaMeaning": beta_meaning(betas),
        "testMeanLogLikelihood": mean_log_likelihood(test_set, scorer),
        "metrics": compare(test_set, scorer),
        "sensitivity": sensitivity(test_set, scorer, simulated),
        "note": (
            "Nhãn do khách ảo chọn (mô phỏng trên mạng lưới thật), không phải hành vi thật. "
            "Kết quả chỉ chứng minh phương pháp ước lượng và lợi thế so với các cách sắp xếp đơn giản."
            if simulated
            else "Nhãn là hành trình khách bấm xem trên màn hình (hoặc do tập tải lên ghi), không chứng minh khách đã đi hành trình đó."
        ),
    }
    return {"card": card, "model": betas_to_json(betas)}

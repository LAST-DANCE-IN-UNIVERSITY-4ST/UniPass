"""Small builders shared by the journey-ranking tests. Candidate numbers are arbitrary features; no fare is calculated here."""

from __future__ import annotations

import csv
import os

from application.journey_dataset import build_samples, read_candidates
from application.journey_datasets import BUILTIN_ID, SOURCE_BUILTIN, save_dataset
from domain.journey_ranking import Candidate


def make_candidate_sets(n: int) -> list[list[Candidate]]:
    """n queries with two or three candidates each, different from query to query and the same on every run."""
    sets = []
    for i in range(n):
        base = 10 + (i * 7) % 40
        sets.append(
            [
                Candidate("J1", base, 3 + i % 4, 1 + i % 3, 0, 3000 + 100 * (i % 9)),
                Candidate("J2", base - 4, 5, 2 + i % 5, 1 + i % 2, 3300 + 100 * (i % 7)),
                *([Candidate("J3", base + 6, 2, 0, 0, 2500)] if i % 3 == 0 else []),
            ]
        )
    return sets


def write_candidates(data_dir: str, candidate_sets: list[list[Candidate]]) -> None:
    """data/candidates.csv as scripts/collect_journey_candidates.py writes it."""
    os.makedirs(data_dir, exist_ok=True)
    with open(os.path.join(data_dir, "candidates.csv"), "w", encoding="utf-8", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["query_id", "candidate_id", "in_vehicle_min", "wait_min", "walk_min", "transfers", "fare_vnd"])
        for q, candidates in enumerate(candidate_sets, start=1):
            for c in candidates:
                writer.writerow([f"Q{q:05d}", c.id, c.in_vehicle_min, c.wait_min, c.walk_min, c.transfers, c.fare_vnd])


def seed_builtin(data_dir: str, n_queries: int = 320) -> dict:
    """candidates.csv and the built-in dataset made from it, like scripts/simulate_journey_choices.py."""
    write_candidates(data_dir, make_candidate_sets(n_queries))
    samples = build_samples(read_candidates(os.path.join(data_dir, "candidates.csv")), 42)
    return save_dataset(data_dir, BUILTIN_ID, "Tập gốc thử", SOURCE_BUILTIN, samples, 42, "test")

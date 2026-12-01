"""Gives every collected query a simulated passenger group and a chosen candidate, and writes the built-in dataset.

Run from api/ after collect_journey_candidates.py: python scripts/simulate_journey_choices.py
Input: data/candidates.csv. Output: data/datasets/builtin/ (journey_choices.csv and card.json).
The labels are simulated (.vibe/UNI-91 Q37, Q44); the card says so. Source: SPECS 1.28, 1.36.
"""

from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from application.journey_dataset import build_samples, group_counts, read_candidates  # noqa: E402
from application.journey_datasets import BUILTIN_ID, SOURCE_BUILTIN, save_dataset  # noqa: E402

SEED = 42
DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")


def main() -> None:
    candidate_sets = read_candidates(os.path.join(DATA_DIR, "candidates.csv"))
    samples = build_samples(candidate_sets, SEED)
    save_dataset(
        DATA_DIR,
        BUILTIN_ID,
        "Tập mô phỏng gốc",
        SOURCE_BUILTIN,
        samples,
        SEED,
        "Ứng viên thật từ bộ tìm đường trên mạng lưới đã nạp; nhãn do bốn nhóm khách ảo chọn theo hệ số giả định.",
    )
    print(f"queries={len(samples)} groups={group_counts(samples)}")


if __name__ == "__main__":
    main()

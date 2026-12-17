"""Gives every collected query a simulated passenger (an entitlement type or none) and a chosen candidate, and writes the built-in dataset.

Run from api/ after collect_journey_candidates.py: python scripts/simulate_journey_choices.py
Input: data/candidates.csv. Output: data/datasets/builtin/journey_choices.csv (read only in the image, SPECS Q67).
The labels are simulated (.vibe/UNI-91 Q37, Q69); the weights of each persona are assumptions of the experiment.
Source: SPECS 1.28, 1.58, Q69.
"""

from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from application.journey_dataset import build_samples, entitlement_counts, read_candidates, write_choices  # noqa: E402

SEED = 42
DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")


def main() -> None:
    candidate_sets = read_candidates(os.path.join(DATA_DIR, "candidates.csv"))
    samples = build_samples(candidate_sets, SEED)
    write_choices(os.path.join(DATA_DIR, "datasets", "builtin", "journey_choices.csv"), samples)
    print(f"queries={len(samples)} entitlements={entitlement_counts(samples)}")


if __name__ == "__main__":
    main()

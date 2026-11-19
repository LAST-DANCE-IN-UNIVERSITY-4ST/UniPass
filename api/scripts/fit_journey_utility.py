"""Trains a journey-ranking model on the built-in dataset and saves it as a version.

Run from api/: python scripts/fit_journey_utility.py [--algorithm LOGIT] [--dataset builtin]
The first version is put in service by itself; later ones are only saved (activate them from the admin screen). The labels
are simulated (.vibe/UNI-91 Q37). Source: SPECS 1.40, 1.41.
"""

from __future__ import annotations

import argparse
import json
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from application.journey_datasets import BUILTIN_ID  # noqa: E402
from application.journey_model_store import ALGORITHMS  # noqa: E402
from application.journey_training import train  # noqa: E402

DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--algorithm", default="LOGIT", choices=ALGORITHMS)
    parser.add_argument("--dataset", default=BUILTIN_ID)
    args = parser.parse_args()
    card = train(DATA_DIR, MODELS_DIR, args.dataset, args.algorithm)
    keys = ("versionId", "algorithm", "datasetId", "nQueries", "nTrain", "nTest", "betas", "betaMeaning", "importance", "active", "warning")
    print(json.dumps({k: card[k] for k in keys}, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()

"""Trains the base journey-ranking model on the built-in dataset and writes it as the read-only base version of the image.

Run from api/: python scripts/fit_journey_utility.py
Output: models/journey/versions/v001-logit/ (card.json and model.json). The server keeps every other version in its database
(.vibe/UNI-91 SPECS 1.57, Q67). The labels are simulated (Q37, Q69). Source: SPECS 1.54, 1.56.
"""

from __future__ import annotations

import json
import os
import sys
from datetime import datetime, timezone

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from application.journey_datasets import builtin_dataset  # noqa: E402
from application.journey_training import train_from_rows  # noqa: E402

DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")
VERSION_ID = "v001-logit"


def main() -> None:
    dataset = builtin_dataset(DATA_DIR)
    result = train_from_rows(dataset["queries"], "BUILT_IN")
    card = {
        "versionId": VERSION_ID,
        "versionNo": 1,
        "modelVersion": "v1",
        "datasetId": "builtin",
        "datasetName": dataset["card"]["name"],
        "trainedAt": datetime.now(timezone.utc).isoformat(),
        **result["card"],
    }
    folder = os.path.join(MODELS_DIR, "journey", "versions", VERSION_ID)
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "card.json"), "w", encoding="utf-8") as handle:
        json.dump(card, handle, indent=2, ensure_ascii=False)
    with open(os.path.join(folder, "model.json"), "w", encoding="utf-8") as handle:
        json.dump(result["model"], handle, indent=2, ensure_ascii=False)
    keys = ("nQueries", "nTrain", "nTest", "betas", "deltas", "betaMeaning", "entitlementCounts", "warning")
    print(json.dumps({k: card[k] for k in keys}, indent=2, ensure_ascii=False))
    print(json.dumps(card["metrics"], indent=2))


if __name__ == "__main__":
    main()

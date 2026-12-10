"""Prints the evaluation stored in the card of the base version of the image: four rankers on held-out queries, and the sensitivity run.

Run from api/ after fit_journey_utility.py: python scripts/evaluate_journey_ranking.py
The numbers are written by training from the held-out 20 percent of the queries; this script only reads them.
Source: SPECS 1.27, 1.29.
"""

from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from application.journey_model_store import load_base_card  # noqa: E402

MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")


def main() -> None:
    card = load_base_card(MODELS_DIR)
    if card is None:
        raise SystemExit("no base model: run scripts/fit_journey_utility.py first")
    print(f"model {card['modelCode']} {card['modelVersion']} ({card['algorithm']}), {card['nTest']} held-out queries")
    for name, m in card["metrics"].items():
        print(f"  {name:15} top1={m['top1']:.3f} mrr={m['mrr']:.3f} ndcg3={m['ndcg3']:.3f}")
    print("sensitivity (hand weights vs trained, top1):")
    for scenario, result in card["sensitivity"].items():
        print(f"  {scenario:14} hand={result['handWeights']['top1']:.3f} trained={result['learnedModel']['top1']:.3f}")


if __name__ == "__main__":
    main()

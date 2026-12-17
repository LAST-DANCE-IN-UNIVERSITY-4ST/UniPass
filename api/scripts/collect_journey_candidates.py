"""Collects real journey candidates from a running UniPass server (step 1 of the journey-ranking dataset).

Run from api/ with the server up: python scripts/collect_journey_candidates.py --pairs 3000
Each query asks POST /journeys/recommend, so the candidates, their minutes and their fares are what the planner and the
fare service really return on the seeded network. Only queries with two or more candidates are kept: with one there is
nothing to choose. The fare is a feature copied from the server, never computed here.
Output: data/candidates.csv. Source: .vibe/UNI-91 SPECS 1.28, Q43.
"""

from __future__ import annotations

import argparse
import csv
import json
import os
import random
import urllib.request
from concurrent.futures import ThreadPoolExecutor

DEFAULT_BASE_URL = "http://localhost:8080/api/v1"
DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
# Points are placed within this many degrees of a stop (about 300 m) so a nearby stop exists.
JITTER_DEG = 0.0027


def _get(url: str):
    with urllib.request.urlopen(url, timeout=30) as response:
        return json.load(response)


def _post(url: str, body: dict):
    request = urllib.request.Request(
        url,
        data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json", "Cookie": "XSRF-TOKEN=t", "X-XSRF-TOKEN": "t"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)


def load_stops(base_url: str) -> list[dict]:
    data = _get(base_url + "/stops")["data"]
    stops = data if isinstance(data, list) else data.get("content", [])
    return [s for s in stops if s.get("latitude") is not None and s.get("longitude") is not None]


def _point(rng: random.Random, stop: dict, as_coordinate: bool) -> dict:
    if not as_coordinate:
        return {"type": "STOP", "stopId": stop["stopId"]}
    return {
        "type": "COORDINATE",
        "latitude": round(stop["latitude"] + rng.uniform(-JITTER_DEG, JITTER_DEG), 6),
        "longitude": round(stop["longitude"] + rng.uniform(-JITTER_DEG, JITTER_DEG), 6),
    }


def make_requests(stops: list[dict], count: int, seed: int) -> list[dict]:
    rng = random.Random(seed)
    requests = []
    while len(requests) < count:
        a, b = rng.sample(stops, 2)
        requests.append(
            {
                "origin": _point(rng, a, rng.random() < 0.5),
                "destination": _point(rng, b, rng.random() < 0.5),
                "priority": "BALANCED",
            }
        )
    return requests


def features(journey: dict) -> dict:
    """Minutes on a vehicle, waiting and walking, transfers and the payable fare of one returned journey."""
    legs = journey["legs"]
    return {
        "in_vehicle_min": sum(leg["minutes"] for leg in legs if leg["mode"] != "WALK"),
        "wait_min": sum(leg["waitMinutes"] for leg in legs),
        "walk_min": sum(leg["minutes"] for leg in legs if leg["mode"] == "WALK"),
        "transfers": journey["transfers"],
        "fare_vnd": journey["totalFareVnd"],
    }


def ask(base_url: str, body: dict) -> list[dict]:
    try:
        data = _post(base_url + "/journeys/recommend", body).get("data") or {}
    except Exception:  # a failed call only drops that query
        return []
    return [features(j) for j in data.get("journeys", [])]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default=os.environ.get("UNIPASS_API_URL", DEFAULT_BASE_URL))
    parser.add_argument("--pairs", type=int, default=3000)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--workers", type=int, default=8)
    parser.add_argument("--out", default=os.path.join(DATA_DIR, "candidates.csv"))
    args = parser.parse_args()

    stops = load_stops(args.base_url)
    requests = make_requests(stops, args.pairs, args.seed)
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        answers = list(pool.map(lambda body: ask(args.base_url, body), requests))

    os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
    kept = 0
    with open(args.out, "w", encoding="utf-8", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["query_id", "candidate_id", "in_vehicle_min", "wait_min", "walk_min", "transfers", "fare_vnd"])
        for candidates in answers:
            if len(candidates) < 2:
                continue
            kept += 1
            for index, c in enumerate(candidates, start=1):
                writer.writerow(
                    [f"Q{kept:05d}", f"J{index}", c["in_vehicle_min"], c["wait_min"], c["walk_min"], c["transfers"], c["fare_vnd"]]
                )
    print(f"stops={len(stops)} asked={len(requests)} answered={sum(1 for a in answers if a)} kept(>=2 candidates)={kept}")


if __name__ == "__main__":
    main()

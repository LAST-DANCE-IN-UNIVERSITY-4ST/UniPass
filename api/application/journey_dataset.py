"""The journey-choice dataset: real candidates from the server, labels from simulated passengers (offline only).

Candidates come from POST /journeys/recommend on the seeded network (scripts/collect_journey_candidates.py). The label
"chosen" is NOT observed behaviour unless the dataset says otherwise: each query gets a simulated passenger group whose
hidden weights are an assumption of the experiment, anchored on the order of magnitude of docs 04 §5.2, and the passenger
picks by a multinomial logit with Gumbel noise. Fares are features copied from the server; nothing here computes a fare.
Source: .vibe/UNI-91 SPECS 1.28, 1.38, 1.39, Q37, Q44, Q45.
"""

from __future__ import annotations

import csv
import io
import os
from dataclasses import dataclass, replace

import numpy as np

from domain.journey_ranking import Betas, Candidate, Profile, utility

MIN_QUERIES = 300  # Q43: below this the model card warns that the data is not enough.
CSV_COLUMNS = (
    "query_id",
    "group",
    "priority",
    "has_period_ticket",
    "wallet_low",
    "candidate_id",
    "in_vehicle_min",
    "wait_min",
    "walk_min",
    "transfers",
    "fare_vnd",
    "chosen",
)
PRIORITIES = ("FASTEST", "BALANCED", "SAVER")


@dataclass(frozen=True)
class Group:
    """A simulated passenger group: its share of queries, the profile it maps to and its hidden weights."""

    share: float
    priority: str
    has_period_ticket: bool
    wallet_low: bool
    betas: Betas
    story: str


# Hidden weights are assumptions of the experiment (Q44): minutes-equivalent per minute, per transfer, per 1,000 VND.
GROUPS: dict[str, Group] = {
    "STUDENT": Group(0.30, "SAVER", False, True, Betas(0.05, 0.09, 0.12, 0.70, 0.12), "nhạy cước, ví thấp"),
    "OFFICE": Group(0.25, "FASTEST", False, False, Betas(0.07, 0.14, 0.16, 1.00, 0.10), "nhạy thời gian, ưu tiên nhanh"),
    "PASS": Group(0.20, "BALANCED", True, False, Betas(0.05, 0.09, 0.14, 0.90, 0.12), "có vé thời gian, cước 0"),
    "SENIOR": Group(0.25, "BALANCED", False, False, Betas(0.05, 0.12, 0.30, 1.50, 0.12), "ngại đi bộ và chuyển tuyến"),
}


@dataclass(frozen=True)
class Sample:
    """One query: its candidates, the group and profile, and the index of the chosen candidate."""

    query_id: str
    group: str
    candidates: list[Candidate]
    profile: Profile
    chosen: int


def read_candidates(path: str) -> list[list[Candidate]]:
    """Candidates grouped by query, in file order."""
    queries: dict[str, list[Candidate]] = {}
    with open(path, encoding="utf-8", newline="") as handle:
        for row in csv.DictReader(handle):
            queries.setdefault(row["query_id"], []).append(
                Candidate(
                    row["candidate_id"],
                    int(row["in_vehicle_min"]),
                    int(row["wait_min"]),
                    int(row["walk_min"]),
                    int(row["transfers"]),
                    int(row["fare_vnd"]),
                )
            )
    return list(queries.values())


def normalized_shares(shares: dict[str, float] | None) -> list[float]:
    """Shares of the four groups in GROUPS order as probabilities; the given shares must add up to 100 (percent)."""
    if shares is None:
        return [g.share for g in GROUPS.values()]
    unknown = set(shares) - set(GROUPS)
    if unknown:
        raise ValueError(f"unknown group: {sorted(unknown)}")
    values = [float(shares.get(name, 0.0)) for name in GROUPS]
    if any(v < 0 for v in values) or abs(sum(values) - 100.0) > 0.01:
        raise ValueError("the group shares must not be negative and must add up to 100")
    return [v / 100.0 for v in values]


def build_samples(
    candidate_sets: list[list[Candidate]], seed: int, shares: dict[str, float] | None = None
) -> list[Sample]:
    """Assign each query a group and let that group choose. `shares` sets the percent of each group (default Q44)."""
    rng = np.random.default_rng(seed)
    names = list(GROUPS)
    probabilities = normalized_shares(shares)
    samples = []
    for index, candidates in enumerate(candidate_sets, start=1):
        name = names[int(rng.choice(len(names), p=probabilities))]
        group = GROUPS[name]
        profile = Profile(group.priority, group.has_period_ticket, group.wallet_low)
        seen = [replace(c, fare_vnd=0) for c in candidates] if group.has_period_ticket else list(candidates)
        noisy = [utility(c, group.betas, profile) + rng.gumbel() for c in seen]
        samples.append(Sample(f"Q{index:05d}", name, seen, profile, int(np.argmax(noisy))))
    return samples


def rechoose(samples: list[Sample], seed: int, group_betas: dict[str, Betas]) -> list[Sample]:
    """Same queries, groups and candidates; the choices are drawn again with other hidden weights (sensitivity run)."""
    rng = np.random.default_rng(seed)
    redrawn = []
    for s in samples:
        betas = group_betas.get(s.group, GROUPS[s.group].betas)
        noisy = [utility(c, betas, s.profile) + rng.gumbel() for c in s.candidates]
        redrawn.append(replace(s, chosen=int(np.argmax(noisy))))
    return redrawn


def csv_text(samples: list[Sample]) -> str:
    out = io.StringIO()
    writer = csv.writer(out, lineterminator="\n")
    writer.writerow(CSV_COLUMNS)
    for s in samples:
        for i, c in enumerate(s.candidates):
            writer.writerow(
                [s.query_id, s.group, s.profile.priority, int(s.profile.has_period_ticket), int(s.profile.wallet_low),
                 c.id, c.in_vehicle_min, c.wait_min, c.walk_min, c.transfers, c.fare_vnd, int(i == s.chosen)]
            )
    return out.getvalue()


def write_choices(path: str, samples: list[Sample]) -> None:
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="") as handle:
        handle.write(csv_text(samples))


def _whole(value: str, line: int, column: str) -> int:
    """A whole number of zero or more; a decimal, a negative or text is an error naming the line (SPECS 1.39)."""
    try:
        number = int(value)
    except (TypeError, ValueError):
        raise ValueError(f"dòng {line}: cột {column} phải là số nguyên, nhận được {value!r}") from None
    if number < 0:
        raise ValueError(f"dòng {line}: cột {column} không được âm")
    return number


def parse_choices_csv(text: str, max_rows: int | None = None) -> list[Sample]:
    """Reads a choices CSV; every query needs two or more candidates and exactly one chosen row (SPECS 1.39, Q45)."""
    reader = csv.DictReader(io.StringIO(text))
    missing = [c for c in CSV_COLUMNS if c not in (reader.fieldnames or [])]
    if missing:
        raise ValueError(f"thiếu cột: {', '.join(missing)}")
    rows: dict[str, list[tuple[int, dict]]] = {}
    for count, row in enumerate(reader, start=1):
        line = count + 1  # the header is line 1
        if max_rows is not None and count > max_rows:
            raise ValueError(f"quá {max_rows} dòng dữ liệu")
        rows.setdefault(row["query_id"], []).append((line, row))
    samples = []
    for query_id, group_rows in rows.items():
        parsed = []
        chosen = []
        for line, r in group_rows:
            if r["priority"] not in PRIORITIES:
                raise ValueError(f"dòng {line}: priority phải là một trong {', '.join(PRIORITIES)}")
            for flag in ("has_period_ticket", "wallet_low", "chosen"):
                if _whole(r[flag], line, flag) > 1:
                    raise ValueError(f"dòng {line}: cột {flag} chỉ nhận 0 hoặc 1")
            parsed.append(
                Candidate(
                    r["candidate_id"],
                    _whole(r["in_vehicle_min"], line, "in_vehicle_min"),
                    _whole(r["wait_min"], line, "wait_min"),
                    _whole(r["walk_min"], line, "walk_min"),
                    _whole(r["transfers"], line, "transfers"),
                    _whole(r["fare_vnd"], line, "fare_vnd"),
                )
            )
            if r["chosen"] == "1":
                chosen.append(len(parsed) - 1)
        first_line, first = group_rows[0]
        if len(group_rows) < 2:
            raise ValueError(f"dòng {first_line}: truy vấn {query_id} cần từ 2 ứng viên")
        if len(chosen) != 1:
            raise ValueError(f"dòng {first_line}: truy vấn {query_id} phải có đúng một dòng chosen=1")
        group = (first["group"] or "").strip()
        if not group or len(group) > 20:
            raise ValueError(f"dòng {first_line}: cột group không được trống và tối đa 20 ký tự")
        profile = Profile(first["priority"], first["has_period_ticket"] == "1", first["wallet_low"] == "1")
        samples.append(Sample(query_id, group, parsed, profile, chosen[0]))
    if not samples:
        raise ValueError("tệp không có dòng dữ liệu")
    return samples


def read_choices(path: str) -> list[Sample]:
    """Reads a stored dataset file back into samples."""
    with open(path, encoding="utf-8-sig", newline="") as handle:
        return parse_choices_csv(handle.read())


def group_counts(samples: list[Sample]) -> dict[str, int]:
    counts: dict[str, int] = {}
    for s in samples:
        counts[s.group] = counts.get(s.group, 0) + 1
    return counts

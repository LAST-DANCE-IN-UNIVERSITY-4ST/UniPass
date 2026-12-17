"""The journey-choice dataset: real candidates from the server, labels from simulated passengers (offline only).

Candidates come from POST /journeys/recommend on the seeded network (scripts/collect_journey_candidates.py). The label
"chosen" is NOT observed behaviour unless the dataset says otherwise: each simulated query gets a persona (one entitlement type
of tblEntitlementType, or none) whose hidden weights are an assumption of the experiment, anchored on the order of magnitude of
docs 04 §5.2, and the passenger picks by a multinomial logit with Gumbel noise. Fares are features copied from the server;
nothing here computes a fare.
Source: .vibe/UNI-91 SPECS 1.28, 1.38, 1.39, 1.56, 1.58, Q37, Q44, Q45, Q58, Q69.
"""

from __future__ import annotations

import csv
import io
import os
from dataclasses import dataclass, replace
from datetime import datetime

import numpy as np

from domain.journey_ranking import ENTITLEMENT_CODES, Betas, Candidate, Profile, utility

MIN_QUERIES = 300  # Q43: below this the model card warns that the data is not enough.
CSV_COLUMNS = (
    "query_id",
    "searched_at",
    "entitlements",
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
REQUIRED_COLUMNS = tuple(c for c in CSV_COLUMNS if c not in ("searched_at", "entitlements"))
PRIORITIES = ("FASTEST", "BALANCED", "SAVER")
NO_ENTITLEMENT = "NONE"  # the key of the queries of a passenger who holds no entitlement type


@dataclass(frozen=True)
class Persona:
    """A simulated passenger: its share of queries, the profile it maps to and its hidden weights (an assumption, Q69)."""

    share: float
    priority: str
    has_period_ticket: bool
    wallet_low: bool
    entitlements: tuple[str, ...]
    betas: Betas
    story: str


# Hidden weights are assumptions of the experiment (Q69): per minute on the vehicle, waiting, walking, per transfer, per 1,000 VND.
# Every entitlement type has at least 6 percent of the queries so that each reaches the 30 queries the fit needs (Q58).
PERSONAS: dict[str, Persona] = {
    "NONE": Persona(0.32, "BALANCED", False, False, (), Betas(0.05, 0.10, 0.14, 0.85, 0.12), "không có loại đối tượng"),
    "NONE_PASS": Persona(0.15, "BALANCED", True, False, (), Betas(0.05, 0.09, 0.14, 0.90, 0.12), "có vé thời gian, cước 0"),
    "FREE_ELDERLY": Persona(0.10, "BALANCED", False, False, ("FREE_ELDERLY",), Betas(0.05, 0.12, 0.30, 1.50, 0.12), "ngại đi bộ và chuyển tuyến"),
    "FREE_CHILD_UNDER6": Persona(0.06, "BALANCED", False, False, ("FREE_CHILD_UNDER6",), Betas(0.05, 0.10, 0.20, 1.20, 0.12), "đi cùng người lớn, ngại chuyển tuyến"),
    "FREE_DISABLED": Persona(0.07, "BALANCED", False, False, ("FREE_DISABLED",), Betas(0.05, 0.12, 0.30, 1.40, 0.12), "ngại đi bộ và chuyển tuyến"),
    "FREE_MERIT": Persona(0.06, "BALANCED", False, False, ("FREE_MERIT",), Betas(0.05, 0.10, 0.16, 0.90, 0.10), "gần như khách phổ thông"),
    "FREE_POOR": Persona(0.08, "SAVER", False, True, ("FREE_POOR",), Betas(0.05, 0.09, 0.12, 0.70, 0.12), "nhạy cước, ví thấp"),
    "PRIORITY_STUDENT": Persona(0.10, "SAVER", False, True, ("PRIORITY_STUDENT",), Betas(0.05, 0.09, 0.12, 0.70, 0.12), "nhạy cước, ví thấp"),
    "PRIORITY_IZ_WORKER": Persona(0.06, "FASTEST", False, False, ("PRIORITY_IZ_WORKER",), Betas(0.07, 0.18, 0.16, 1.00, 0.10), "ngại chờ, ưu tiên nhanh"),
}


@dataclass(frozen=True)
class Sample:
    """One query: its candidates, the profile (with the entitlement codes), when it was made, and the index of the chosen candidate."""

    query_id: str
    candidates: list[Candidate]
    profile: Profile
    chosen: int
    searched_at: str | None = None


def persona_of(sample: Sample) -> str | None:
    """The simulated persona of a sample, read from its profile; None when the sample does not match one (real or uploaded data)."""
    held = sample.profile.entitlements
    if len(held) == 1 and held[0] in PERSONAS:
        return held[0]
    if not held:
        return "NONE_PASS" if sample.profile.has_period_ticket else NO_ENTITLEMENT
    return None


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
    """Shares of the personas in PERSONAS order as probabilities; the given shares must add up to 100 (percent)."""
    if shares is None:
        return [p.share for p in PERSONAS.values()]
    unknown = set(shares) - set(PERSONAS)
    if unknown:
        raise ValueError(f"unknown persona: {sorted(unknown)}")
    values = [float(shares.get(name, 0.0)) for name in PERSONAS]
    if any(v < 0 for v in values) or abs(sum(values) - 100.0) > 0.01:
        raise ValueError("the persona shares must not be negative and must add up to 100")
    return [v / 100.0 for v in values]


def build_samples(
    candidate_sets: list[list[Candidate]], seed: int, shares: dict[str, float] | None = None, searched_at: str | None = None
) -> list[Sample]:
    """Give each query a persona and let that persona choose. `shares` sets the percent of each persona (default Q69)."""
    rng = np.random.default_rng(seed)
    names = list(PERSONAS)
    probabilities = normalized_shares(shares)
    samples = []
    for index, candidates in enumerate(candidate_sets, start=1):
        persona = PERSONAS[names[int(rng.choice(len(names), p=probabilities))]]
        profile = Profile(persona.priority, persona.has_period_ticket, persona.wallet_low, persona.entitlements)
        seen = [replace(c, fare_vnd=0) for c in candidates] if persona.has_period_ticket else list(candidates)
        # The hidden weights already include what makes this persona different, so the utility is read without the entitlement deltas.
        plain = replace(profile, entitlements=())
        noisy = [utility(c, persona.betas, plain) + rng.gumbel() for c in seen]
        samples.append(Sample(f"Q{index:05d}", seen, profile, int(np.argmax(noisy)), searched_at))
    return samples


def rechoose(samples: list[Sample], seed: int, persona_betas: dict[str, Betas]) -> list[Sample]:
    """Same queries, personas and candidates; the choices are drawn again with other hidden weights (sensitivity run)."""
    rng = np.random.default_rng(seed)
    redrawn = []
    for s in samples:
        name = persona_of(s)
        betas = persona_betas.get(name, PERSONAS[name].betas)
        plain = replace(s.profile, entitlements=())
        noisy = [utility(c, betas, plain) + rng.gumbel() for c in s.candidates]
        redrawn.append(replace(s, chosen=int(np.argmax(noisy))))
    return redrawn


def csv_text(samples: list[Sample]) -> str:
    out = io.StringIO()
    writer = csv.writer(out, lineterminator="\n")
    writer.writerow(CSV_COLUMNS)
    for s in samples:
        for i, c in enumerate(s.candidates):
            writer.writerow(
                [s.query_id, s.searched_at or "", "|".join(s.profile.entitlements), s.profile.priority,
                 int(s.profile.has_period_ticket), int(s.profile.wallet_low), c.id, c.in_vehicle_min, c.wait_min,
                 c.walk_min, c.transfers, c.fare_vnd, int(i == s.chosen)]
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


def _entitlements(value: str, line: int) -> tuple[str, ...]:
    """Codes of tblEntitlementType joined by a vertical bar; an unknown or repeated code is an error naming the line."""
    codes = tuple(c.strip() for c in (value or "").split("|") if c.strip())
    for code in codes:
        if code not in ENTITLEMENT_CODES:
            raise ValueError(f"dòng {line}: cột entitlements có mã không hợp lệ {code!r}")
    if len(set(codes)) != len(codes):
        raise ValueError(f"dòng {line}: cột entitlements lặp mã")
    return codes


def _searched_at(value: str, line: int) -> str | None:
    """An ISO 8601 date-time, or empty; anything else is an error naming the line."""
    text = (value or "").strip()
    if not text:
        return None
    try:
        datetime.fromisoformat(text.replace("Z", "+00:00"))
    except ValueError:
        raise ValueError(f"dòng {line}: cột searched_at phải là ngày giờ ISO 8601, nhận được {text!r}") from None
    return text


def parse_choices_csv(text: str, max_rows: int | None = None) -> list[Sample]:
    """Reads a choices CSV; every query needs two or more candidates and exactly one chosen row (SPECS 1.39, Q45).

    The columns `searched_at` and `entitlements` are optional (a missing one is empty). A leftover `group` column is ignored.
    """
    reader = csv.DictReader(io.StringIO(text))
    missing = [c for c in REQUIRED_COLUMNS if c not in (reader.fieldnames or [])]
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
        profile = Profile(
            first["priority"],
            first["has_period_ticket"] == "1",
            first["wallet_low"] == "1",
            _entitlements(first.get("entitlements", ""), first_line),
        )
        samples.append(Sample(query_id, parsed, profile, chosen[0], _searched_at(first.get("searched_at", ""), first_line)))
    if not samples:
        raise ValueError("tệp không có dòng dữ liệu")
    return samples


def read_choices(path: str) -> list[Sample]:
    """Reads a stored dataset file back into samples."""
    with open(path, encoding="utf-8-sig", newline="") as handle:
        return parse_choices_csv(handle.read())


def entitlement_counts(samples: list[Sample]) -> dict[str, int]:
    """Queries per entitlement code; a query holding several codes counts once under each; no code counts under NONE."""
    counts: dict[str, int] = {}
    for s in samples:
        keys = s.profile.entitlements or (NO_ENTITLEMENT,)
        for key in keys:
            counts[key] = counts.get(key, 0) + 1
    return counts


def samples_to_queries(samples: list[Sample]) -> list[dict]:
    """The JSON shape the server sends and receives: one object per query with its candidates and the chosen index."""
    return [
        {
            "queryId": s.query_id,
            "searchedAt": s.searched_at,
            "entitlements": list(s.profile.entitlements),
            "priority": s.profile.priority,
            "hasPeriodTicket": s.profile.has_period_ticket,
            "walletLow": s.profile.wallet_low,
            "candidates": [
                {"id": c.id, "inVehicleMin": c.in_vehicle_min, "waitMin": c.wait_min, "walkMin": c.walk_min,
                 "transfers": c.transfers, "fareVnd": c.fare_vnd}
                for c in s.candidates
            ],
            "chosenIndex": s.chosen,
        }
        for s in samples
    ]


def queries_to_samples(queries: list[dict]) -> list[Sample]:
    """The reverse of samples_to_queries, for the queries the server sends to train on."""
    return [
        Sample(
            q["queryId"],
            [Candidate(c["id"], c["inVehicleMin"], c["waitMin"], c["walkMin"], c["transfers"], c["fareVnd"]) for c in q["candidates"]],
            Profile(q["priority"], q["hasPeriodTicket"], q["walletLow"], tuple(q.get("entitlements") or ())),
            q["chosenIndex"],
            q.get("searchedAt"),
        )
        for q in queries
    ]

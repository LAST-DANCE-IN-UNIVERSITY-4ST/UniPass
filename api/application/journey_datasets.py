"""The datasets the journey-ranking model can be trained on: list, view, simulate, upload (SPECS 1.36 to 1.39).

A dataset is a folder data/datasets/<datasetId>/ with journey_choices.csv and card.json. The id is made by the system, never taken
from a file name, so an upload cannot write outside the data folder. Sources: BUILT_IN (the original set), SIMULATED (drawn from
the real candidates with chosen group shares), UPLOADED (a CSV the administrator sends). Limits: Q45, Q46.
"""

from __future__ import annotations

import json
import os
import re
import secrets
import shutil
from datetime import datetime, timezone

import numpy as np

from application.journey_errors import DatasetNotFoundError, DatasetProtectedError, DuplicateNameError, LimitReachedError
from application.journey_dataset import (
    MIN_QUERIES,
    Sample,
    build_samples,
    csv_text,
    group_counts,
    parse_choices_csv,
    read_candidates,
    read_choices,
)

BUILTIN_ID = "builtin"
SOURCE_BUILTIN = "BUILT_IN"
SOURCE_SIMULATED = "SIMULATED"
SOURCE_UPLOADED = "UPLOADED"
MAX_EXTRA_DATASETS = 20  # Q46: datasets other than the built-in one
MAX_UPLOAD_BYTES = 5 * 1024 * 1024  # Q45
MAX_UPLOAD_ROWS = 20_000  # Q45
_ID = re.compile(r"^[a-z0-9-]{1,60}$")


def _root(data_dir: str) -> str:
    return os.path.join(data_dir, "datasets")


def _folder(data_dir: str, dataset_id: str) -> str:
    if not _ID.match(dataset_id or ""):
        raise DatasetNotFoundError(dataset_id)
    return os.path.join(_root(data_dir), dataset_id)


def _new_id(prefix: str) -> str:
    return f"{prefix}-{datetime.now(timezone.utc).strftime('%Y%m%d%H%M%S')}-{secrets.token_hex(2)}"


def _write_json(path: str, payload: dict) -> None:
    temporary = path + ".tmp"
    with open(temporary, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, indent=2, ensure_ascii=False)
    os.replace(temporary, path)


def same_name(a: str, b: str) -> bool:
    """Two names are the same when they differ only in case or in extra spaces (SPECS 1.47)."""
    return " ".join(a.split()).casefold() == " ".join(b.split()).casefold()


def _unique_name(data_dir: str, name: str, fallback: str) -> str:
    """The name to use: a given name must be free (DuplicateNameError otherwise); an empty one becomes the fallback, with (2), (3)... if taken."""
    cleaned = " ".join((name or "").split())[:80]
    taken = [c["name"] for c in list_datasets(data_dir)]
    if cleaned:
        if any(same_name(cleaned, t) for t in taken):
            raise DuplicateNameError(f"Đã có tập dữ liệu tên \"{cleaned}\". Hãy đặt tên khác.")
        return cleaned
    candidate, number = fallback, 1
    while any(same_name(candidate, t) for t in taken):
        number += 1
        candidate = f"{fallback} ({number})"
    return candidate


def save_dataset(data_dir: str, dataset_id: str, name: str, source: str, samples: list[Sample], seed: int | None, note: str) -> dict:
    """Writes the CSV and the card of a dataset and returns the card."""
    folder = _folder(data_dir, dataset_id)
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, "journey_choices.csv"), "w", encoding="utf-8", newline="") as handle:
        handle.write(csv_text(samples))
    card = {
        "datasetId": dataset_id,
        "name": name,
        "source": source,
        "nQueries": len(samples),
        "nRows": sum(len(s.candidates) for s in samples),
        "groupCounts": group_counts(samples),
        "enoughData": len(samples) >= MIN_QUERIES,
        "seed": seed,
        "createdAt": datetime.now(timezone.utc).isoformat(),
        "note": note,
    }
    _write_json(os.path.join(folder, "card.json"), card)
    return card


def list_datasets(data_dir: str) -> list[dict]:
    """All dataset cards, the built-in one first, then the newest."""
    root = _root(data_dir)
    if not os.path.isdir(root):
        return []
    cards = []
    for entry in os.listdir(root):
        path = os.path.join(root, entry, "card.json")
        if os.path.isfile(path):
            with open(path, encoding="utf-8") as handle:
                cards.append(json.load(handle))
    cards.sort(key=lambda c: c["createdAt"], reverse=True)
    cards.sort(key=lambda c: c["datasetId"] != BUILTIN_ID)  # stable: the built-in one first, then the newest
    return cards


def get_card(data_dir: str, dataset_id: str) -> dict:
    path = os.path.join(_folder(data_dir, dataset_id), "card.json")
    if not os.path.isfile(path):
        raise DatasetNotFoundError(dataset_id)
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def load_samples(data_dir: str, dataset_id: str) -> list[Sample]:
    get_card(data_dir, dataset_id)
    return read_choices(os.path.join(_folder(data_dir, dataset_id), "journey_choices.csv"))


def dataset_rows(data_dir: str, dataset_id: str, page: int, size: int) -> dict:
    """One page of the candidate rows of a dataset, in file order, as plain values a person can read (SPECS 1.37)."""
    get_card(data_dir, dataset_id)
    items = []
    total = 0
    first = page * size
    for sample in read_choices(os.path.join(_folder(data_dir, dataset_id), "journey_choices.csv")):
        for index, c in enumerate(sample.candidates):
            if first <= total < first + size:
                items.append(
                    {
                        "queryId": sample.query_id,
                        "group": sample.group,
                        "inVehicleMin": c.in_vehicle_min,
                        "waitMin": c.wait_min,
                        "walkMin": c.walk_min,
                        "transfers": c.transfers,
                        "fareVnd": c.fare_vnd,
                        "chosen": index == sample.chosen,
                    }
                )
            total += 1
    return {"items": items, "page": page, "size": size, "total": total}


def delete_dataset(data_dir: str, dataset_id: str) -> None:
    """Deletes a dataset and its folder. The built-in one is refused; versions trained from the dataset are not touched (SPECS 1.48)."""
    get_card(data_dir, dataset_id)
    if dataset_id == BUILTIN_ID:
        raise DatasetProtectedError(dataset_id)
    shutil.rmtree(_folder(data_dir, dataset_id))


def _check_extra_limit(data_dir: str) -> None:
    extra = [c for c in list_datasets(data_dir) if c["datasetId"] != BUILTIN_ID]
    if len(extra) >= MAX_EXTRA_DATASETS:
        raise LimitReachedError(f"đã có {MAX_EXTRA_DATASETS} tập dữ liệu tạo thêm; không tạo thêm")


def create_simulated(data_dir: str, name: str, n_queries: int, shares: dict[str, float], seed: int) -> dict:
    """A new SIMULATED dataset: n real candidate sets chosen at random, labelled by simulated groups with the given shares."""
    _check_extra_limit(data_dir)
    candidate_sets = read_candidates(os.path.join(data_dir, "candidates.csv"))
    if n_queries < 2 or n_queries > len(candidate_sets):
        raise ValueError(f"số truy vấn phải từ 2 đến {len(candidate_sets)} (số ứng viên thật hiện có)")
    chosen = np.random.default_rng(seed).choice(len(candidate_sets), size=n_queries, replace=False)
    samples = build_samples([candidate_sets[int(i)] for i in sorted(chosen)], seed, shares)
    return save_dataset(
        data_dir,
        _new_id("sim"),
        _unique_name(data_dir, name, f"Mô phỏng {n_queries} truy vấn"),
        SOURCE_SIMULATED,
        samples,
        seed,
        "Ứng viên thật từ bộ tìm đường; nhãn do khách ảo chọn theo hệ số giả định.",
    )


def save_uploaded(data_dir: str, name: str, raw: bytes) -> dict:
    """A new UPLOADED dataset from a CSV body; the file name on disk is made by the system (SPECS 1.39, Q45)."""
    _check_extra_limit(data_dir)
    if len(raw) > MAX_UPLOAD_BYTES:
        raise ValueError("tệp lớn hơn 5 MB")
    try:
        text = raw.decode("utf-8-sig")
    except UnicodeDecodeError:
        raise ValueError("tệp phải là UTF-8") from None
    samples = parse_choices_csv(text, MAX_UPLOAD_ROWS)
    return save_dataset(
        data_dir,
        _new_id("up"),
        _unique_name(data_dir, name, "Tập tải lên"),
        SOURCE_UPLOADED,
        samples,
        None,
        "Tập do quản trị viên tải lên; hệ thống không biết nhãn là hành vi thật hay mô phỏng.",
    )

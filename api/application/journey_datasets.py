"""Dataset helpers of the journey-ranking model. Keeps no state: the server owns the datasets in its database (SPECS 1.57, Q65, Q66).

What is left here: read the built-in dataset that ships in the image (read only, Q67), and read and check a CSV the administrator sends. Each returns the queries as JSON-ready dicts and a short card.
Source: .vibe/UNI-91 SPECS 1.39, 1.53, 1.57, Q45, Q67.
"""

from __future__ import annotations

import os

from application.journey_dataset import (
    MIN_QUERIES,
    Sample,
    entitlement_counts,
    parse_choices_csv,
    read_choices,
    samples_to_queries,
)

BUILTIN_ID = "builtin"
SOURCE_BUILTIN = "BUILT_IN"
SOURCE_UPLOADED = "UPLOADED"
MAX_UPLOAD_BYTES = 5 * 1024 * 1024  # Q45
MAX_UPLOAD_ROWS = 20_000  # Q45


def _card(name: str, source: str, samples: list[Sample], seed: int | None, note: str) -> dict:
    return {
        "name": name,
        "source": source,
        "nQueries": len(samples),
        "nRows": sum(len(s.candidates) for s in samples),
        "entitlementCounts": entitlement_counts(samples),
        "enoughData": len(samples) >= MIN_QUERIES,
        "seed": seed,
        "note": note,
    }


def builtin_dataset(data_dir: str) -> dict:
    """The built-in dataset that ships in the image: its card and every query (read only, SPECS Q67)."""
    folder = os.path.join(data_dir, "datasets", BUILTIN_ID)
    samples = read_choices(os.path.join(folder, "journey_choices.csv"))
    return {
        "card": _card(
            "Tập mô phỏng gốc", SOURCE_BUILTIN, samples, 42,
            "Ứng viên thật từ bộ tìm đường trên mạng lưới đã nạp; nhãn do khách ảo theo loại đối tượng chọn theo hệ số giả định.",
        ),
        "queries": samples_to_queries(samples),
    }


def parse_uploaded(raw: bytes) -> dict:
    """Reads and checks a CSV body; the queries it holds, or ValueError naming the first bad line (SPECS 1.39, Q45)."""
    if len(raw) > MAX_UPLOAD_BYTES:
        raise ValueError("tệp lớn hơn 5 MB")
    try:
        text = raw.decode("utf-8-sig")
    except UnicodeDecodeError:
        raise ValueError("tệp phải là UTF-8") from None
    samples = parse_choices_csv(text, MAX_UPLOAD_ROWS)
    return {
        "card": _card(
            "Tập tải lên", SOURCE_UPLOADED, samples, None,
            "Tập do quản trị viên tải lên; hệ thống không biết nhãn là hành vi thật hay mô phỏng.",
        ),
        "queries": samples_to_queries(samples),
    }

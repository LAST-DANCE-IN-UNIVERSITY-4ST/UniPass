"""Versions of the journey-ranking model on disk, and the one in service (SPECS 1.40, 1.41, Q46, Q47).

models/journey/versions/<versionId>/ holds card.json and the model (model.json for LOGIT, model.joblib for the classifiers).
models/journey/active.json names the version that answers POST /journeys/rank. Training only adds a version; the version in
service changes only when activate_version is called (or when none was in service yet).
"""

from __future__ import annotations

import json
import os
import re
import shutil
from dataclasses import dataclass

import joblib

from application.journey_errors import DuplicateNameError, LimitReachedError, VersionInUseError, VersionNotFoundError
from domain.journey_ranking import Betas

ALGORITHMS = ("LOGIT", "DECISION_TREE", "RANDOM_FOREST", "GRADIENT_BOOSTING")
MODEL_CODES = {
    "LOGIT": "JOURNEY_RANK_MNL",
    "DECISION_TREE": "JOURNEY_RANK_DT",
    "RANDOM_FOREST": "JOURNEY_RANK_RF",
    "GRADIENT_BOOSTING": "JOURNEY_RANK_GB",
}
MAX_VERSIONS = 20  # Q46
_ID = re.compile(r"^[a-z0-9-]{1,60}$")


@dataclass(frozen=True)
class JourneyModel:
    """The model in service: its identity and either logit weights or a trained classifier."""

    model_code: str
    model_version: str
    algorithm: str
    betas: Betas | None
    classifier: object | None

    @property
    def contrib_available(self) -> bool:
        return self.betas is not None


def _root(models_dir: str) -> str:
    return os.path.join(models_dir, "journey")


def _versions_root(models_dir: str) -> str:
    return os.path.join(_root(models_dir), "versions")


def _active_path(models_dir: str) -> str:
    return os.path.join(_root(models_dir), "active.json")


def _write_json(path: str, payload: dict) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    temporary = path + ".tmp"
    with open(temporary, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, indent=2, ensure_ascii=False)
    os.replace(temporary, path)


def _read_json(path: str) -> dict:
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def active_version_id(models_dir: str) -> str | None:
    path = _active_path(models_dir)
    return _read_json(path)["versionId"] if os.path.isfile(path) else None


def _cards(models_dir: str) -> list[dict]:
    root = _versions_root(models_dir)
    if not os.path.isdir(root):
        return []
    cards = []
    for entry in os.listdir(root):
        path = os.path.join(root, entry, "card.json")
        if os.path.isfile(path):
            cards.append(_read_json(path))
    return cards


def _counter_path(models_dir: str) -> str:
    return os.path.join(_root(models_dir), "counter.json")


def _last_version_no(models_dir: str) -> int:
    path = _counter_path(models_dir)
    return int(_read_json(path)["lastNo"]) if os.path.isfile(path) else 0


def next_version_no(models_dir: str) -> int:
    """One more than the highest number ever given (a deleted number is not given again); LimitReachedError at 20 versions (Q46)."""
    cards = _cards(models_dir)
    if len(cards) >= MAX_VERSIONS:
        raise LimitReachedError(f"đã có {MAX_VERSIONS} phiên bản; không tạo thêm")
    return max(_last_version_no(models_dir), max((c["versionNo"] for c in cards), default=0)) + 1


def save_version(models_dir: str, card: dict, betas: Betas | None, classifier: object | None) -> None:
    """Writes the card and the model of a new version; does not change the version in service."""
    folder = os.path.join(_versions_root(models_dir), card["versionId"])
    os.makedirs(folder, exist_ok=True)
    if betas is not None:
        _write_json(os.path.join(folder, "model.json"), {"betas": {k: v for k, v in betas.__dict__.items()}})
    else:
        joblib.dump(classifier, os.path.join(folder, "model.joblib"))
    _write_json(os.path.join(folder, "card.json"), card)
    _write_json(_counter_path(models_dir), {"lastNo": max(_last_version_no(models_dir), card["versionNo"])})


def list_versions(models_dir: str) -> list[dict]:
    """All version cards, newest first, each with `active` true for the one in service."""
    active = active_version_id(models_dir)
    cards = sorted(_cards(models_dir), key=lambda c: c["versionNo"], reverse=True)
    return [{**c, "active": c["versionId"] == active} for c in cards]


def _card_of(models_dir: str, version_id: str) -> dict:
    if not _ID.match(version_id or ""):
        raise VersionNotFoundError(version_id)
    path = os.path.join(_versions_root(models_dir), version_id, "card.json")
    if not os.path.isfile(path):
        raise VersionNotFoundError(version_id)
    return _read_json(path)


def activate_version(models_dir: str, version_id: str) -> dict:
    """Puts a version in service for /journeys/rank; choosing an older one goes back to it. Returns its card."""
    card = _card_of(models_dir, version_id)
    _write_json(_active_path(models_dir), {"versionId": version_id})
    return {**card, "active": True}


def active_card(models_dir: str) -> dict | None:
    version_id = active_version_id(models_dir)
    if version_id is None:
        return None
    return {**_card_of(models_dir, version_id), "active": True}


def load_active_model(models_dir: str) -> JourneyModel | None:
    """The model in service, or None when nothing has been trained and activated yet."""
    card = active_card(models_dir)
    if card is None:
        return None
    folder = os.path.join(_versions_root(models_dir), card["versionId"])
    code = MODEL_CODES[card["algorithm"]]
    if card["algorithm"] == "LOGIT":
        return JourneyModel(code, card["modelVersion"], "LOGIT", Betas(**_read_json(os.path.join(folder, "model.json"))["betas"]), None)
    return JourneyModel(code, card["modelVersion"], card["algorithm"], None, joblib.load(os.path.join(folder, "model.joblib")))


def update_version(models_dir: str, version_id: str, label: str, description: str) -> dict:
    """Changes only the display name (80 characters) and the note (300) of a version; nothing else on the card or the model (SPECS 1.45)."""
    card = _card_of(models_dir, version_id)
    cleaned = " ".join((label or "").split())[:80]
    if cleaned and any(
        c["versionId"] != version_id and " ".join(c.get("label", "").split()).casefold() == cleaned.casefold() for c in _cards(models_dir)
    ):
        raise DuplicateNameError(f"Đã có phiên bản tên \"{cleaned}\". Hãy đặt tên khác.")
    card["label"] = cleaned
    card["description"] = (description or "").strip()[:300]
    _write_json(os.path.join(_versions_root(models_dir), version_id, "card.json"), card)
    return {**card, "active": version_id == active_version_id(models_dir)}


def delete_version(models_dir: str, version_id: str) -> None:
    """Deletes a version and its folder; the version in service cannot be deleted (SPECS 1.46)."""
    _card_of(models_dir, version_id)
    if version_id == active_version_id(models_dir):
        raise VersionInUseError(version_id)
    shutil.rmtree(os.path.join(_versions_root(models_dir), version_id))

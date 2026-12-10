"""Versions of the AI Guard model on disk (UNI-97 SPECS Q38 a). Same idea as the journey-ranking store, with two differences.

models/guard/versions/<versionId>/ holds card.json and model.joblib. There is NO active.json: which version is ACTIVE or SHADOW is
decided and audited by tblAiModelRegistry in Spring Boot, and a scoring call names the version it wants. The SHA-256 of model.joblib is
stored in the card and checked before every load, so a replaced file is refused.
"""

from __future__ import annotations

import hashlib
import json
import os
import re

import joblib

from application.guard_errors import GuardArtifactMismatchError, GuardVersionNotFoundError

_ID = re.compile(r"^g[0-9]{3}-[a-z]{1,12}$")
SHORT_NAMES = {"ISOLATION_FOREST": "iforest", "RANDOM_FOREST": "rforest"}


def versions_dir(models_dir: str) -> str:
    """models/guard/versions under the models folder."""
    return os.path.join(models_dir, "guard", "versions")


def next_version_id(models_dir: str, algorithm: str) -> str:
    """g001-iforest, g002-rforest and so on: one running number over all versions."""
    directory = versions_dir(models_dir)
    numbers = [int(name[1:4]) for name in os.listdir(directory) if _ID.match(name)] if os.path.isdir(directory) else []
    return f"g{(max(numbers) + 1) if numbers else 1:03d}-{SHORT_NAMES[algorithm]}"


def sha256_of(path: str) -> str:
    """Hex SHA-256 of a file."""
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def save_version(models_dir: str, version_id: str, bundle: dict, card: dict) -> dict:
    """Writes model.joblib, then card.json carrying the file's SHA-256; returns the finished card."""
    directory = os.path.join(versions_dir(models_dir), version_id)
    os.makedirs(directory, exist_ok=True)
    model_path = os.path.join(directory, "model.joblib")
    joblib.dump(bundle, model_path)
    finished = {**card, "artifactSha256": sha256_of(model_path)}
    with open(os.path.join(directory, "card.json"), "w", encoding="utf-8") as handle:
        json.dump(finished, handle, ensure_ascii=False, indent=2)
    return finished


def load_card(models_dir: str, version_id: str) -> dict:
    """card.json of one version; GuardVersionNotFoundError when it is missing or the id is not valid."""
    if not _ID.match(version_id):
        raise GuardVersionNotFoundError(version_id)
    path = os.path.join(versions_dir(models_dir), version_id, "card.json")
    if not os.path.isfile(path):
        raise GuardVersionNotFoundError(version_id)
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def list_cards(models_dir: str) -> list[dict]:
    """Every version's card, newest first (the highest running number first)."""
    directory = versions_dir(models_dir)
    if not os.path.isdir(directory):
        return []
    ids = sorted((name for name in os.listdir(directory) if _ID.match(name)), reverse=True)
    return [load_card(models_dir, version_id) for version_id in ids]


def load_bundle(models_dir: str, version_id: str, expected_sha256: str | None = None) -> tuple[dict, dict]:
    """(bundle, card) of one version after checking the file against the card's SHA-256 and, when given, the registry's SHA-256."""
    card = load_card(models_dir, version_id)
    model_path = os.path.join(versions_dir(models_dir), version_id, "model.joblib")
    if not os.path.isfile(model_path):
        raise GuardVersionNotFoundError(version_id)
    actual = sha256_of(model_path)
    if actual != card["artifactSha256"] or (expected_sha256 is not None and actual != expected_sha256):
        raise GuardArtifactMismatchError(version_id)
    return joblib.load(model_path), card

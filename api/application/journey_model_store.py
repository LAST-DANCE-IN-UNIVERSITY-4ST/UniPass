"""The base journey-ranking model that ships in the image (read only). Keeps no state; the server owns every other version.

models/journey/versions/v001-logit/ holds card.json and model.json. It is the model that answers when the server has none in service
(SPECS 1.57, Q67, Q68). It is never written, activated or deleted from here.
Source: .vibe/UNI-91 SPECS 1.57, Q67, Q68.
"""

from __future__ import annotations

import json
import os
from dataclasses import dataclass

from domain.journey_ranking import Betas

BASE_VERSION_ID = "v001-logit"
MODEL_CODE = "JOURNEY_RANK_MNL"


@dataclass(frozen=True)
class JourneyModel:
    """A model that can rank: its identity and the logit weights."""

    model_code: str
    model_version: str
    betas: Betas


def _read_json(path: str) -> dict:
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def base_folder(models_dir: str) -> str:
    return os.path.join(models_dir, "journey", "versions", BASE_VERSION_ID)


def betas_from_payload(payload: dict) -> Betas:
    """The weights from the JSON the server stores (`betas` and `deltas` keys, camelCase or snake_case names)."""
    common = payload.get("betas", payload)
    return Betas(
        float(common.get("inVehicle", common.get("in_vehicle"))),
        float(common["wait"]),
        float(common["walk"]),
        float(common["transfer"]),
        float(common["cost"]),
        deltas={
            code: {f: float(v) for f, v in values.items()}
            for code, values in (payload.get("deltas") or common.get("deltas") or {}).items()
        },
    )


def load_base_card(models_dir: str) -> dict | None:
    """The card of the base version, or None when the image does not carry it."""
    path = os.path.join(base_folder(models_dir), "card.json")
    return _read_json(path) if os.path.isfile(path) else None


def load_base_model(models_dir: str) -> JourneyModel | None:
    """The base model that ranks when the request carries no weights, or None when the image does not carry it."""
    path = os.path.join(base_folder(models_dir), "model.json")
    card = load_base_card(models_dir)
    if card is None or not os.path.isfile(path):
        return None
    return JourneyModel(MODEL_CODE, card["modelVersion"], betas_from_payload(_read_json(path)))

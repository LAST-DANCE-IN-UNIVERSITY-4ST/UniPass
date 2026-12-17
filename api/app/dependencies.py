"""Loads the trained models once per process and hands them to routers."""

from __future__ import annotations

import os
from functools import lru_cache

import joblib

from application.journey_model_store import JourneyModel, load_base_model

DEFAULT_ARTIFACT_PATH = os.path.join(os.path.dirname(__file__), "..", "models", "ticket_accept_logreg.joblib")
MODEL_CODE = "TICKET_ACCEPT_LOGREG"
MODEL_VERSION = "1.0.0"

JOURNEY_DEFAULT_MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")
JOURNEY_DEFAULT_DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")


def journey_models_dir() -> str:
    """The folder that holds models/journey/ (the read-only base version); AI_JOURNEY_MODELS_DIR moves it."""
    return os.environ.get("AI_JOURNEY_MODELS_DIR", JOURNEY_DEFAULT_MODELS_DIR)


def guard_models_dir() -> str:
    """The folder that holds models/guard/versions/ (AI Guard versions); AI_GUARD_MODELS_DIR moves it (UNI-97)."""
    return os.environ.get("AI_GUARD_MODELS_DIR", JOURNEY_DEFAULT_MODELS_DIR)


def journey_data_dir() -> str:
    """The folder that holds datasets/builtin and candidates.csv (read only); AI_JOURNEY_DATA_DIR moves it."""
    return os.environ.get("AI_JOURNEY_DATA_DIR", JOURNEY_DEFAULT_DATA_DIR)


@lru_cache(maxsize=1)
def get_base_journey_model() -> JourneyModel | None:
    """The base journey-ranking model that ships in the image; it ranks when a request carries no weights (SPECS Q67, Q68)."""
    return load_base_model(journey_models_dir())


@lru_cache(maxsize=1)
def get_model():
    artifact_path = os.environ.get("AI_RECOMMENDATION_MODEL_PATH", DEFAULT_ARTIFACT_PATH)
    return joblib.load(artifact_path)

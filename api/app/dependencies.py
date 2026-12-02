"""Loads the trained models once per process and hands them to routers."""

from __future__ import annotations

import os
from functools import lru_cache

import joblib

from application.journey_model_store import JourneyModel, load_active_model

DEFAULT_ARTIFACT_PATH = os.path.join(os.path.dirname(__file__), "..", "models", "ticket_accept_logreg.joblib")
MODEL_CODE = "TICKET_ACCEPT_LOGREG"
MODEL_VERSION = "1.0.0"

JOURNEY_DEFAULT_MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")
JOURNEY_DEFAULT_DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")


def journey_models_dir() -> str:
    """The folder that holds models/journey/ (the versions and the one in service); AI_JOURNEY_MODELS_DIR moves it."""
    return os.environ.get("AI_JOURNEY_MODELS_DIR", JOURNEY_DEFAULT_MODELS_DIR)


def guard_models_dir() -> str:
    """The folder that holds models/guard/versions/ (AI Guard versions); AI_GUARD_MODELS_DIR moves it (UNI-97)."""
    return os.environ.get("AI_GUARD_MODELS_DIR", JOURNEY_DEFAULT_MODELS_DIR)


def journey_data_dir() -> str:
    """The folder that holds datasets/ and candidates.csv; AI_JOURNEY_DATA_DIR moves it."""
    return os.environ.get("AI_JOURNEY_DATA_DIR", JOURNEY_DEFAULT_DATA_DIR)


@lru_cache(maxsize=1)
def get_journey_model() -> JourneyModel | None:
    """The version of the journey-ranking model in service, or None when none has been trained and activated yet."""
    return load_active_model(journey_models_dir())


@lru_cache(maxsize=1)
def get_model():
    artifact_path = os.environ.get("AI_RECOMMENDATION_MODEL_PATH", DEFAULT_ARTIFACT_PATH)
    return joblib.load(artifact_path)

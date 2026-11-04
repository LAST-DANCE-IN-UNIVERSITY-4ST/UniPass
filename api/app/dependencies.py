"""Loads the trained acceptance-probability model once per process and hands it to routers."""

from __future__ import annotations

import os
from functools import lru_cache

import joblib

DEFAULT_ARTIFACT_PATH = os.path.join(os.path.dirname(__file__), "..", "models", "ticket_accept_logreg.joblib")
MODEL_CODE = "TICKET_ACCEPT_LOGREG"
MODEL_VERSION = "1.0.0"


@lru_cache(maxsize=1)
def get_model():
    artifact_path = os.environ.get("AI_RECOMMENDATION_MODEL_PATH", DEFAULT_ARTIFACT_PATH)
    return joblib.load(artifact_path)

"""Errors of the AI Guard model store and training. The router maps each one to an HTTP status (UNI-97 PLAN section 6)."""

from __future__ import annotations


class GuardVersionNotFoundError(Exception):
    """No version with this id exists on disk."""


class GuardArtifactMismatchError(Exception):
    """The model file does not match the SHA-256 that was recorded for it, so it is not loaded (de-xuat T-B5)."""


class GuardTrainingDataError(Exception):
    """The rows cannot train a model: too few rows or only one class."""

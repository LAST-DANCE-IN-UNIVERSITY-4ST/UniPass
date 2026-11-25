"""Domain errors of the journey-ranking datasets and versions. The router maps them to HTTP (404, 409)."""

from __future__ import annotations


class DatasetNotFoundError(Exception):
    """No dataset has this id."""


class VersionNotFoundError(Exception):
    """No model version has this id."""


class VersionInUseError(Exception):
    """The version is the one in service and cannot be deleted (SPECS 1.46)."""


class DatasetProtectedError(Exception):
    """The built-in dataset cannot be deleted (SPECS 1.48)."""


class DuplicateNameError(Exception):
    """Another dataset or version already has this name (SPECS 1.47). The message says which."""


class LimitReachedError(Exception):
    """A limit of Q46 is reached (20 extra datasets, 20 versions); nothing is deleted."""

"""Progress of the one training that may run at a time (UNI-97): a stage code and a percent the screen polls while Train or Retrain runs.

The stages and their percents are fixed here so the screen can show a real bar. Nothing is stored: a restart means idle.
"""

from __future__ import annotations

import threading

STAGES = {
    "SPLIT": 10,
    "FIT": 30,
    "THRESHOLD": 50,
    "EVALUATE": 65,
    "CROSS_VALIDATE": 80,
    "IMPORTANCE": 90,
    "SAVE": 97,
    "DONE": 100,
}

_lock = threading.Lock()
_state = {"stage": "IDLE", "percent": 0, "running": False}


def start() -> None:
    """Marks a training as started at zero."""
    with _lock:
        _state.update({"stage": "SPLIT", "percent": 0, "running": True})


def advance(stage: str) -> None:
    """Moves to a stage; the percent comes from STAGES."""
    with _lock:
        _state.update({"stage": stage, "percent": STAGES[stage], "running": stage != "DONE"})


def finish() -> None:
    """Back to idle after the version is saved or the training failed."""
    with _lock:
        _state.update({"stage": "IDLE", "percent": 0, "running": False})


def snapshot() -> dict:
    """A copy of the current progress."""
    with _lock:
        return dict(_state)

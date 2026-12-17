"""Names and order of the seven AI Guard features (UNI-97 SPECS Q34 a). Pure; the order is the one the model is trained on.

Spring Boot is the only place that computes the features (one feature builder, Q36 a); this module only fixes their names so the
training matrix and the scoring matrix line up. Source: .vibe/UNI-97/PLAN.md section 6.
"""

from __future__ import annotations

FEATURE_ORDER = (
    "distinct_devices_10m_max",
    "min_inter_tap_seconds",
    "max_implied_speed_kmh",
    "overlapping_open_rides",
    "qr_expired_attempts_24h",
    "deny_attempts_24h",
    "duplicate_tap_attempts_24h",
)

# Features whose robust z-score can be computed (continuous). The others are counts, mostly 0 or 1, so their MAD is 0 (SPECS Q11 a).
CONTINUOUS_FEATURES = ("min_inter_tap_seconds", "max_implied_speed_kmh")

# Used when a card has no pair of taps: a large gap and no speed, so the card looks calm on those two features.
MISSING_MIN_INTER_TAP_SECONDS = 86400.0
MISSING_SPEED_KMH = 0.0


def to_vector(features: dict[str, float | None]) -> list[float]:
    """One row of numbers in FEATURE_ORDER; a missing value takes the calm default (SPECS Q10 a: a tap without a stop is skipped)."""
    defaults = {
        "min_inter_tap_seconds": MISSING_MIN_INTER_TAP_SECONDS,
        "max_implied_speed_kmh": MISSING_SPEED_KMH,
    }
    vector = []
    for name in FEATURE_ORDER:
        value = features.get(name)
        vector.append(float(value) if value is not None else float(defaults.get(name, 0.0)))
    return vector


def to_matrix(rows: list[dict[str, float | None]]) -> list[list[float]]:
    """A matrix with one row per card, columns in FEATURE_ORDER."""
    return [to_vector(row) for row in rows]

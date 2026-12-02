"""Request bodies of the AI Guard endpoints (UNI-97). Field names are camelCase on the wire, like the Spring Boot DTOs."""

from __future__ import annotations

from pydantic import BaseModel, ConfigDict, Field


class _Wire(BaseModel):
    model_config = ConfigDict(populate_by_name=True)


class GuardRow(_Wire):
    key: str = Field(min_length=1, max_length=64)
    features: dict[str, float | None]
    label: int | None = Field(default=None, ge=0, le=1)
    group: str | None = Field(default=None, max_length=30, description="CoverageType of the card's latest ride, for the group ratio (QG4).")


class GuardConfig(_Wire):
    k: int = Field(ge=1, description="Cases staff can review per day (Precision@k and the cap of alerts).")
    c_fn: int = Field(alias="cFn", ge=0, description="Cost of a missed fraud.")
    c_fp: int = Field(alias="cFp", ge=0, description="Cost of a false alarm.")
    speed_ceiling_kmh: int = Field(alias="speedCeilingKmh", ge=1, description="Ceiling of the plain speed rule used as a baseline.")
    duplicate_tap_seconds: int = Field(alias="duplicateTapSeconds", ge=1, description="Gap of the plain short-gap rule used as a baseline.")


class TrainRequest(_Wire):
    algorithm: str
    rows: list[GuardRow] = Field(min_length=10)
    config: GuardConfig
    seed: int = 42


class RetrainRequest(_Wire):
    parent_version_id: str = Field(alias="parentVersionId")
    rows: list[GuardRow] = Field(min_length=10)
    seed: int = 42


class ScoreRow(_Wire):
    key: str = Field(min_length=1, max_length=64)
    features: dict[str, float | None]


class ScoreRequest(_Wire):
    version_id: str = Field(alias="versionId")
    expected_sha256: str | None = Field(default=None, alias="expectedSha256", min_length=64, max_length=64)
    rows: list[ScoreRow] = Field(min_length=1)

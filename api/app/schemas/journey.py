from typing import Any, Literal

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel


class _CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class JourneyCandidate(_CamelModel):
    id: str = Field(min_length=1, max_length=40)
    in_vehicle_min: int = Field(ge=0, strict=True, description="Minutes on a vehicle.")
    wait_min: int = Field(ge=0, strict=True, description="Estimated minutes waiting.")
    walk_min: int = Field(ge=0, strict=True, description="Minutes walking.")
    transfers: int = Field(ge=0, strict=True, description="Number of transfers.")
    fare_vnd: int = Field(
        ge=0, strict=True, description="Payable fare in VND, already computed by Spring Boot; a feature only."
    )


class JourneyProfile(_CamelModel):
    priority: Literal["FASTEST", "BALANCED", "SAVER"]
    has_period_ticket: bool
    wallet_low: bool
    entitlements: list[str] = Field(
        default_factory=list, max_length=7, description="EntitlementCode of the passenger's approved entitlements; may be empty."
    )


class RankModel(_CamelModel):
    """The weights of the model in service, sent with each request so the service keeps no state (SPECS 1.57, Q68)."""

    model_code: str = Field(min_length=1, max_length=40)
    model_version: str = Field(min_length=1, max_length=40)
    betas: dict[str, float] = Field(description="in_vehicle, wait, walk, transfer, cost.")
    deltas: dict[str, dict[str, float]] = Field(
        default_factory=dict, description="Extra weight of wait, walk and transfer per entitlement code."
    )


class RankRequest(_CamelModel):
    candidates: list[JourneyCandidate] = Field(min_length=1, max_length=10)
    profile: JourneyProfile
    model: RankModel | None = Field(default=None, description="Absent: the base model of the image ranks.")


class RankedJourney(_CamelModel):
    id: str
    score: float
    probability: float = Field(ge=0.0, le=1.0)
    contrib: dict[str, float]


class RankResponse(_CamelModel):
    ranking: list[RankedJourney]
    model_code: str
    model_version: str


class QueryRecord(_CamelModel):
    """One query of a dataset: the profile, the candidates shown and the index of the chosen one."""

    query_id: str = Field(min_length=1, max_length=60)
    searched_at: str | None = None
    entitlements: list[str] = Field(default_factory=list, max_length=7)
    priority: Literal["FASTEST", "BALANCED", "SAVER"]
    has_period_ticket: bool
    wallet_low: bool
    candidates: list[JourneyCandidate] = Field(min_length=2, max_length=10)
    chosen_index: int = Field(ge=0, strict=True)


class DatasetCard(_CamelModel):
    name: str
    source: Literal["BUILT_IN", "SIMULATED", "UPLOADED"]
    n_queries: int
    n_rows: int
    entitlement_counts: dict[str, int]
    enough_data: bool
    seed: int | None = None
    note: str


class DatasetPayload(_CamelModel):
    """A dataset the service read, drew or parsed: its card and every query. The server stores it."""

    card: DatasetCard
    queries: list[QueryRecord]


class TrainRequest(_CamelModel):
    queries: list[QueryRecord] = Field(min_length=1, max_length=20000)
    data_source: Literal["BUILT_IN", "SIMULATED", "UPLOADED", "REAL"]
    algorithm: Literal["LOGIT"] = Field(default="LOGIT", description="LOGIT is the only algorithm (SPECS Q64).")
    train_percent: int = Field(default=80, ge=50, le=95, description="Share of the queries that fit the model, 50 to 95; the rest evaluate it (SPECS 1.61).")
    max_iterations: int = Field(default=50, ge=10, le=100, description="Most Newton steps the fit may take (SPECS 1.61).")
    initial_betas: list[float] | None = Field(
        default=None, min_length=5, max_length=5, description="Start and pull of the five common weights, each 0 to 10; empty: the built-in start (SPECS 1.63)."
    )
    l2_common: float = Field(default=30.0, ge=0.1, le=1000.0, description="How hard the five common weights are pulled to the start (SPECS 1.63).")
    l2_entitlement: float = Field(default=2.0, ge=0.1, le=100.0, description="How hard the per-entitlement weights are pulled to zero (SPECS 1.63).")


class TrainResponse(_CamelModel):
    """The card of the run (sizes, entitlement counts, held-out numbers) and the weights to store."""

    card: dict[str, Any]
    model: dict[str, Any]


class BaseModelResponse(_CamelModel):
    """The base model that ships in the image: its card and its weights (read only, SPECS Q67)."""

    card: dict[str, Any]
    model: dict[str, Any]

from typing import Literal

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


class RankRequest(_CamelModel):
    candidates: list[JourneyCandidate] = Field(min_length=1, max_length=10)
    profile: JourneyProfile


class RankedJourney(_CamelModel):
    id: str
    score: float
    probability: float = Field(ge=0.0, le=1.0)
    contrib: dict[str, float]


class RankResponse(_CamelModel):
    ranking: list[RankedJourney]
    model_code: str
    model_version: str


class RankerMetrics(_CamelModel):
    top1: float
    mrr: float
    ndcg3: float


class ModelCardResponse(_CamelModel):
    """The card of one model version: algorithm, dataset, weights or importance, and the held-out numbers (SPECS 1.30, 1.41)."""

    version_id: str
    version_no: int
    model_code: str
    model_version: str
    algorithm: str
    dataset_id: str
    dataset_name: str
    label: str = ""
    description: str = ""
    trained_at: str
    data_source: str = Field(description="SIMULATED_ON_REAL_NETWORK, or UPLOADED when the administrator sent the data.")
    n_queries: int
    n_train: int
    n_test: int
    group_counts: dict[str, int]
    enough_data: bool
    warning: str | None = None
    contrib_available: bool = Field(description="True only for LOGIT: the other algorithms have no factor split.")
    betas: dict[str, float] = {}
    beta_meaning: dict[str, float] = {}
    importance: dict[str, float] = {}
    test_mean_log_likelihood: float
    metrics: dict[str, RankerMetrics]
    sensitivity: dict[str, dict[str, RankerMetrics]] = {}
    note: str
    active: bool = False


class UpdateVersionRequest(_CamelModel):
    label: str = Field(default="", max_length=80, description="Display name of the version; may be empty.")
    description: str = Field(default="", max_length=300, description="A note about the version; may be empty.")


class DatasetCardResponse(_CamelModel):
    dataset_id: str
    name: str
    source: Literal["BUILT_IN", "SIMULATED", "UPLOADED"]
    n_queries: int
    n_rows: int
    group_counts: dict[str, int]
    enough_data: bool
    seed: int | None = None
    created_at: str
    note: str


class DatasetRow(_CamelModel):
    query_id: str
    group: str
    in_vehicle_min: int
    wait_min: int
    walk_min: int
    transfers: int
    fare_vnd: int
    chosen: bool


class DatasetRowsResponse(_CamelModel):
    """One page of the candidate rows of a dataset (SPECS 1.37)."""

    items: list[DatasetRow]
    page: int
    size: int
    total: int


class SimulateDatasetRequest(_CamelModel):
    name: str = Field(default="", max_length=80)
    n_queries: int = Field(ge=2, strict=True, description="Queries to draw from the real candidates.")
    shares: dict[str, float] = Field(description="Percent of STUDENT, OFFICE, PASS, SENIOR; they must add up to 100.")
    seed: int = Field(default=42, strict=True)


class TrainRequest(_CamelModel):
    dataset_id: str = Field(min_length=1, max_length=60)
    algorithm: Literal["LOGIT", "DECISION_TREE", "RANDOM_FOREST", "GRADIENT_BOOSTING"]

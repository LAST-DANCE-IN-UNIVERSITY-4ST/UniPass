import threading

from fastapi import APIRouter, Depends, HTTPException, Query, Request, Response
from fastapi.concurrency import run_in_threadpool

from application import journey_datasets, journey_model_store, journey_training
from application.journey_errors import (
    DatasetNotFoundError,
    DatasetProtectedError,
    DuplicateNameError,
    LimitReachedError,
    VersionInUseError,
    VersionNotFoundError,
)
from application.rank_journeys import rank_journeys
from domain.journey_ranking import Candidate, Profile
from domain.scoring import ModelNotLoadedError

from ..dependencies import get_journey_model, journey_data_dir, journey_models_dir
from ..schemas.journey import (
    DatasetCardResponse,
    DatasetRowsResponse,
    ModelCardResponse,
    RankedJourney,
    RankRequest,
    RankResponse,
    SimulateDatasetRequest,
    TrainRequest,
    UpdateVersionRequest,
)

router = APIRouter()
# One write at a time (training, a new dataset, a version change). Training does not wait: a second one is refused with 409.
_write_lock = threading.Lock()


@router.post("/journeys/rank", response_model=RankResponse, response_model_by_alias=True)
def rank(request: RankRequest, model=Depends(get_journey_model)) -> RankResponse:
    if model is None:
        raise HTTPException(status_code=503, detail="the journey-ranking model has not been loaded")
    candidates = [
        Candidate(c.id, c.in_vehicle_min, c.wait_min, c.walk_min, c.transfers, c.fare_vnd) for c in request.candidates
    ]
    profile = Profile(request.profile.priority, request.profile.has_period_ticket, request.profile.wallet_low)
    try:
        ranked = rank_journeys(candidates, profile, model)
    except ModelNotLoadedError as error:
        raise HTTPException(status_code=503, detail=str(error)) from error
    return RankResponse(
        ranking=[RankedJourney(id=r.id, score=r.score, probability=r.probability, contrib=r.contrib) for r in ranked],
        model_code=model.model_code,
        model_version=model.model_version,
    )


@router.get("/journeys/model", response_model=ModelCardResponse, response_model_by_alias=True)
def model_card() -> ModelCardResponse:
    """The card of the version in service: algorithm, dataset, weights or importance, and held-out numbers (SPECS 1.30)."""
    card = journey_model_store.active_card(journey_models_dir())
    if card is None:
        raise HTTPException(status_code=503, detail="the journey-ranking model has not been trained")
    return ModelCardResponse(**card)


@router.get("/journeys/versions", response_model=list[ModelCardResponse], response_model_by_alias=True)
def versions() -> list[ModelCardResponse]:
    """Every trained version, newest first, with `active` on the one in service (SPECS 1.41)."""
    return [ModelCardResponse(**card) for card in journey_model_store.list_versions(journey_models_dir())]


@router.post("/journeys/versions/{version_id}/activate", response_model=ModelCardResponse, response_model_by_alias=True)
def activate(version_id: str) -> ModelCardResponse:
    """Puts a version in service for /journeys/rank; choosing an older one goes back to it (SPECS 1.41, Q47)."""
    with _write_lock:
        try:
            card = journey_model_store.activate_version(journey_models_dir(), version_id)
        except VersionNotFoundError as error:
            raise HTTPException(status_code=404, detail="no such model version") from error
        get_journey_model.cache_clear()
    return ModelCardResponse(**card)


@router.put("/journeys/versions/{version_id}", response_model=ModelCardResponse, response_model_by_alias=True)
def update_version(version_id: str, request: UpdateVersionRequest) -> ModelCardResponse:
    """Changes the display name and the note of a version, nothing else (SPECS 1.45)."""
    with _write_lock:
        try:
            card = journey_model_store.update_version(journey_models_dir(), version_id, request.label, request.description)
        except VersionNotFoundError as error:
            raise HTTPException(status_code=404, detail="no such model version") from error
        except DuplicateNameError as error:
            raise HTTPException(status_code=409, detail=str(error)) from error
    return ModelCardResponse(**card)


@router.delete("/journeys/versions/{version_id}", status_code=204)
def delete_version(version_id: str) -> Response:
    """Deletes a version that is not in service; the version in service is refused with 409 (SPECS 1.46)."""
    with _write_lock:
        try:
            journey_model_store.delete_version(journey_models_dir(), version_id)
        except VersionNotFoundError as error:
            raise HTTPException(status_code=404, detail="no such model version") from error
        except VersionInUseError as error:
            raise HTTPException(
                status_code=409, detail="Không xóa được phiên bản đang phục vụ. Hãy đưa phiên bản khác vào phục vụ trước."
            ) from error
    return Response(status_code=204)


@router.post("/journeys/train", response_model=ModelCardResponse, response_model_by_alias=True)
def train(request: TrainRequest) -> ModelCardResponse:
    """Trains the chosen algorithm on the chosen dataset and saves a new version; the version in service does not change (SPECS 1.40)."""
    if not _write_lock.acquire(blocking=False):
        raise HTTPException(status_code=409, detail="a training run or another change is already in progress")
    try:
        card = journey_training.train(journey_data_dir(), journey_models_dir(), request.dataset_id, request.algorithm)
        get_journey_model.cache_clear()  # the first version is put in service by itself
    except DatasetNotFoundError as error:
        raise HTTPException(status_code=404, detail="no such dataset") from error
    except LimitReachedError as error:
        raise HTTPException(status_code=409, detail=str(error)) from error
    except ValueError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error
    finally:
        _write_lock.release()
    return ModelCardResponse(**card)


@router.get("/journeys/datasets", response_model=list[DatasetCardResponse], response_model_by_alias=True)
def datasets() -> list[DatasetCardResponse]:
    """The datasets a model can be trained on, the built-in one first (SPECS 1.36)."""
    return [DatasetCardResponse(**card) for card in journey_datasets.list_datasets(journey_data_dir())]


@router.get("/journeys/datasets/{dataset_id}/rows", response_model=DatasetRowsResponse, response_model_by_alias=True)
def dataset_rows(dataset_id: str, page: int = Query(default=0, ge=0), size: int = Query(default=20, ge=1, le=100)) -> DatasetRowsResponse:
    """One page of the rows of a dataset, 20 by default, so every row can be read (SPECS 1.37)."""
    try:
        return DatasetRowsResponse(**journey_datasets.dataset_rows(journey_data_dir(), dataset_id, page, size))
    except DatasetNotFoundError as error:
        raise HTTPException(status_code=404, detail="no such dataset") from error


@router.delete("/journeys/datasets/{dataset_id}", status_code=204)
def delete_dataset(dataset_id: str) -> Response:
    """Deletes a dataset that is not the built-in one; trained versions keep working (SPECS 1.48)."""
    with _write_lock:
        try:
            journey_datasets.delete_dataset(journey_data_dir(), dataset_id)
        except DatasetNotFoundError as error:
            raise HTTPException(status_code=404, detail="no such dataset") from error
        except DatasetProtectedError as error:
            raise HTTPException(status_code=409, detail="Không xóa được tập gốc của hệ thống.") from error
    return Response(status_code=204)


@router.post("/journeys/datasets/simulate", response_model=DatasetCardResponse, response_model_by_alias=True)
def simulate_dataset(request: SimulateDatasetRequest) -> DatasetCardResponse:
    """A new simulated dataset from the real candidates, with the chosen number of queries and group shares (SPECS 1.38)."""
    with _write_lock:
        try:
            card = journey_datasets.create_simulated(
                journey_data_dir(), request.name, request.n_queries, request.shares, request.seed
            )
        except (LimitReachedError, DuplicateNameError) as error:
            raise HTTPException(status_code=409, detail=str(error)) from error
        except FileNotFoundError as error:
            raise HTTPException(status_code=503, detail="the real candidates file is missing") from error
        except ValueError as error:
            raise HTTPException(status_code=422, detail=str(error)) from error
    return DatasetCardResponse(**card)


@router.post("/journeys/datasets/upload", response_model=DatasetCardResponse, response_model_by_alias=True)
async def upload_dataset(request: Request, name: str = Query(default="", max_length=80)) -> DatasetCardResponse:
    """A new dataset from a CSV sent as the request body (text/csv); the id is made by the system (SPECS 1.39, Q45)."""
    declared = request.headers.get("content-length")
    if declared and declared.isdigit() and int(declared) > journey_datasets.MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=422, detail="tệp lớn hơn 5 MB")
    raw = await request.body()

    def save() -> dict:
        with _write_lock:
            return journey_datasets.save_uploaded(journey_data_dir(), name, raw)

    try:
        card = await run_in_threadpool(save)
    except (LimitReachedError, DuplicateNameError) as error:
        raise HTTPException(status_code=409, detail=str(error)) from error
    except ValueError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error
    return DatasetCardResponse(**card)

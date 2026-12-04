import json
import os
import threading

from fastapi import APIRouter, Depends, HTTPException, Request
from fastapi.concurrency import run_in_threadpool

from application import journey_datasets, journey_training
from application.journey_model_store import JourneyModel, betas_from_payload, load_base_card
from application.rank_journeys import rank_journeys
from domain.journey_ranking import Candidate, Profile
from domain.scoring import ModelNotLoadedError

from ..dependencies import get_base_journey_model, journey_data_dir, journey_models_dir
from ..schemas.journey import (
    BaseModelResponse,
    DatasetPayload,
    RankedJourney,
    RankRequest,
    RankResponse,
    TrainRequest,
    TrainResponse,
)

router = APIRouter()
# One training run at a time; a second one is refused with 409. The service keeps no other state (SPECS 1.57).
_train_lock = threading.Lock()


@router.post("/journeys/rank", response_model=RankResponse, response_model_by_alias=True)
def rank(request: RankRequest, base=Depends(get_base_journey_model)) -> RankResponse:
    """Orders the candidates with the weights the request carries, or with the base model of the image (SPECS 1.57, Q68)."""
    if request.model is not None:
        model = JourneyModel(
            request.model.model_code,
            request.model.model_version,
            betas_from_payload({"betas": request.model.betas, "deltas": request.model.deltas}),
        )
    else:
        model = base
    if model is None:
        raise HTTPException(status_code=503, detail="the journey-ranking model has not been loaded")
    candidates = [
        Candidate(c.id, c.in_vehicle_min, c.wait_min, c.walk_min, c.transfers, c.fare_vnd) for c in request.candidates
    ]
    profile = Profile(
        request.profile.priority,
        request.profile.has_period_ticket,
        request.profile.wallet_low,
        tuple(request.profile.entitlements),
    )
    try:
        ranked = rank_journeys(candidates, profile, model)
    except ModelNotLoadedError as error:
        raise HTTPException(status_code=503, detail=str(error)) from error
    return RankResponse(
        ranking=[RankedJourney(id=r.id, score=r.score, probability=r.probability, contrib=r.contrib) for r in ranked],
        model_code=model.model_code,
        model_version=model.model_version,
    )


@router.get("/journeys/builtin/model", response_model=BaseModelResponse, response_model_by_alias=True)
def builtin_model() -> BaseModelResponse:
    """The base model that ships in the image: its card and weights, read only (SPECS 1.57, Q67)."""
    folder = os.path.join(journey_models_dir(), "journey", "versions", "v001-logit")
    card = load_base_card(journey_models_dir())
    path = os.path.join(folder, "model.json")
    if card is None or not os.path.isfile(path):
        raise HTTPException(status_code=503, detail="the base journey-ranking model is missing")
    with open(path, encoding="utf-8") as handle:
        return BaseModelResponse(card=card, model=json.load(handle))


@router.get("/journeys/builtin/dataset", response_model=DatasetPayload, response_model_by_alias=True)
def builtin_dataset() -> DatasetPayload:
    """The built-in dataset that ships in the image, every query, read only (SPECS 1.53, Q67)."""
    try:
        return DatasetPayload(**journey_datasets.builtin_dataset(journey_data_dir()))
    except FileNotFoundError as error:
        raise HTTPException(status_code=503, detail="the built-in dataset is missing") from error


@router.post("/journeys/datasets/parse", response_model=DatasetPayload, response_model_by_alias=True)
async def parse_dataset(request: Request) -> DatasetPayload:
    """Reads and checks a CSV sent as the request body (text/csv) and returns its queries; the server stores them (SPECS 1.39, Q45)."""
    declared = request.headers.get("content-length")
    if declared and declared.isdigit() and int(declared) > journey_datasets.MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=422, detail="tệp lớn hơn 5 MB")
    raw = await request.body()
    try:
        return DatasetPayload(**await run_in_threadpool(journey_datasets.parse_uploaded, raw))
    except ValueError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error


@router.post("/journeys/train", response_model=TrainResponse, response_model_by_alias=True)
async def train(request: TrainRequest) -> TrainResponse:
    """Trains LOGIT on the queries sent and returns the card and the weights; nothing is kept here (SPECS 1.54, 1.57, Q64)."""
    if not _train_lock.acquire(blocking=False):
        raise HTTPException(status_code=409, detail="a training run is already in progress")
    try:
        queries = [q.model_dump(by_alias=True) for q in request.queries]
        result = await run_in_threadpool(journey_training.train_from_rows, queries, request.data_source, request.algorithm,
            request.train_percent, request.max_iterations,
            tuple(request.initial_betas) if request.initial_betas is not None else None, request.l2_common, request.l2_entitlement)
    except ValueError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error
    finally:
        _train_lock.release()
    return TrainResponse(**result)

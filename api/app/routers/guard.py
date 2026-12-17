import threading

from fastapi import APIRouter, HTTPException
from fastapi.concurrency import run_in_threadpool

from application import guard_model_store, guard_progress, guard_score, guard_train
from application.guard_errors import GuardArtifactMismatchError, GuardTrainingDataError, GuardVersionNotFoundError

from ..dependencies import guard_models_dir
from ..schemas.guard import RetrainRequest, ScoreRequest, TrainRequest

router = APIRouter()
# One training at a time. A second one is refused with 409 instead of waiting.
_train_lock = threading.Lock()


def _rows(request_rows) -> list[dict]:
    return [
        {"key": row.key, "features": row.features, "label": getattr(row, "label", None), "group": getattr(row, "group", None)}
        for row in request_rows
    ]


@router.get("/fraud/models")
def list_models() -> list[dict]:
    """Every AI Guard version on disk, newest first. Which one is ACTIVE or SHADOW is decided in Spring Boot (tblAiModelRegistry)."""
    return guard_model_store.list_cards(guard_models_dir())


@router.get("/fraud/models/{version_id}")
def get_model(version_id: str) -> dict:
    try:
        return guard_model_store.load_card(guard_models_dir(), version_id)
    except GuardVersionNotFoundError as error:
        raise HTTPException(status_code=404, detail="version not found") from error


@router.get("/fraud/train-progress")
def train_progress() -> dict:
    """The stage and percent of the training that is running now (idle when none)."""
    return guard_progress.snapshot()


@router.post("/fraud/models/train")
async def train(request: TrainRequest) -> dict:
    """Trains a new version. It only adds a version; it never activates one."""
    return await _run_training(
        lambda: guard_train.train_guard(
            guard_models_dir(), _rows(request.rows), request.algorithm,
            {
                "k": request.config.k, "cFn": request.config.c_fn, "cFp": request.config.c_fp,
                "speedCeilingKmh": request.config.speed_ceiling_kmh,
                "duplicateTapSeconds": request.config.duplicate_tap_seconds,
            },
            request.seed))


@router.post("/fraud/models/retrain")
async def retrain(request: RetrainRequest) -> dict:
    """Learns again with the algorithm and config of a parent version on new rows. It only adds a version."""
    return await _run_training(
        lambda: guard_train.retrain_guard(guard_models_dir(), request.parent_version_id, _rows(request.rows), request.seed))


@router.post("/fraud/score")
def score(request: ScoreRequest) -> dict:
    """Risk score and reasons for each row with one named version. The scorer reads no database and never touches money."""
    try:
        return guard_score.score_guard(guard_models_dir(), request.version_id, _rows(request.rows), request.expected_sha256)
    except GuardVersionNotFoundError as error:
        raise HTTPException(status_code=404, detail="version not found") from error
    except GuardArtifactMismatchError as error:
        raise HTTPException(status_code=422, detail={"code": "ARTIFACT_MISMATCH", "versionId": request.version_id}) from error


async def _run_training(job) -> dict:
    """Runs one training in a worker thread under the single-training lock."""
    if not _train_lock.acquire(blocking=False):
        raise HTTPException(status_code=409, detail="another training is running")
    try:
        return await run_in_threadpool(job)
    except GuardVersionNotFoundError as error:
        raise HTTPException(status_code=404, detail="parent version not found") from error
    except GuardArtifactMismatchError as error:
        raise HTTPException(status_code=422, detail={"code": "ARTIFACT_MISMATCH"}) from error
    except GuardTrainingDataError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error
    finally:
        guard_progress.finish()
        _train_lock.release()

from fastapi import APIRouter, Depends, HTTPException

from application.score_recommendation import score_recommendation
from domain.scoring import ModelNotLoadedError

from ..dependencies import MODEL_CODE, MODEL_VERSION, get_model
from ..schemas.recommendation import ScoreRequest, ScoreResponse

router = APIRouter()


@router.post("/score", response_model=ScoreResponse)
def score(request: ScoreRequest, model=Depends(get_model)) -> ScoreResponse:
    try:
        probability = score_recommendation(request.estimated_saving_vnd, request.rides_count, model)
    except ModelNotLoadedError as error:
        raise HTTPException(status_code=503, detail=str(error)) from error
    return ScoreResponse(acceptance_probability=probability, model_code=MODEL_CODE, model_version=MODEL_VERSION)

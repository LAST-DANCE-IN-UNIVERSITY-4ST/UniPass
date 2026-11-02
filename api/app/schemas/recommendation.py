from pydantic import BaseModel, Field


class ScoreRequest(BaseModel):
    estimated_saving_vnd: int = Field(
        ge=0, strict=True, description="Baseline minus the recommended product's scaled price, VND, never negative."
    )
    rides_count: int = Field(ge=0, strict=True, description="Boardings in the observation window.")


class ScoreResponse(BaseModel):
    acceptance_probability: float = Field(ge=0.0, le=1.0)
    model_code: str
    model_version: str

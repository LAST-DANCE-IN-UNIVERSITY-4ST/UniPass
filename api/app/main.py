from fastapi import FastAPI

from .routers import guard, journey, recommendation

app = FastAPI(
    title="UniPass AI recommendation",
    description="ADR-0003 exception (2026-11-02): trains and serves the ticket-recommendation acceptance-probability "
    "model. Never reads or writes money.",
)
app.include_router(recommendation.router, tags=["recommendation"])
app.include_router(journey.router, tags=["journey"])
app.include_router(guard.router, tags=["guard"])

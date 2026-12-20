import os
from secrets import compare_digest

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from .routers import guard, journey, recommendation


def create_app() -> FastAPI:
    token = os.getenv("AI_SERVICE_TOKEN", "").strip()
    if os.getenv("RENDER", "").lower() == "true" and not token:
        raise RuntimeError("AI_SERVICE_TOKEN is required on Render")

    app = FastAPI(
        title="UniPass AI recommendation",
        description="ADR-0003 exception (2026-11-02): trains and serves the ticket-recommendation acceptance-probability "
        "model. Never reads or writes money.",
    )
    if token:
        expected = f"Bearer {token}".encode()

        # Check before parsing uploaded datasets or training requests. Only the readiness probe is public.
        @app.middleware("http")
        async def require_service_token(request: Request, call_next):
            if request.method != "GET" or request.scope["path"] != "/health":
                supplied = request.headers.get("authorization", "").encode()
                if not compare_digest(supplied, expected):
                    return JSONResponse(
                        {"detail": "Unauthorized"}, status_code=401, headers={"WWW-Authenticate": "Bearer"}
                    )
            return await call_next(request)

    @app.get("/health", include_in_schema=False)
    async def health():
        return {"status": "ok"}

    app.include_router(recommendation.router, tags=["recommendation"])
    app.include_router(journey.router, tags=["journey"])
    app.include_router(guard.router, tags=["guard"])
    return app


app = create_app()

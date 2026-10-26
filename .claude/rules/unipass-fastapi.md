---
paths:
  - "**/*.py"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# FastAPI

The Python API, when a task creates it, lives in `api/`. Domain modules do not import FastAPI, Pydantic, or SQLAlchemy.

## Layout

```text
api/
  app/
    main.py
    routers/
    schemas/
    dependencies.py
  domain/
  application/
  tests/
  pyproject.toml
```

This follows the official multi-file layout (package, `APIRouter`, shared `dependencies`, `include_router` with prefix and tags) and keeps tests out of the importable `app` package. The official tutorial also allows `test_main.py` beside `main.py`; this repo does not, so a deploy does not ship tests.

- One router module per area in the spec (`tickets`, `rides`, `settlement`).
- Path functions validate and map. They call one application use case and map a domain error to `HTTPException`.
- Pydantic models live in `schemas/`. They are the HTTP edge, not the domain.
- Relative imports inside the `app` package, as the official bigger-application guide does.
- Money fields are `int` VND. Reject a float body with 422. Do not coerce it.

## Names

- Module `hold_fare.py`. Function `hold_fare_until_end_of_route`.
- Router function `hold_fare`. Schema `HoldFareRequest`.
- Test `test_t1_hold_keeps_fare_until_end_of_route`.

## pytest

Official: https://fastapi.tiangolo.com/tutorial/testing/

- `fastapi.testclient.TestClient` for synchronous HTTP tests.
- Create the client from `app.main:app`.
- One test function per `TEST.md` row of kind `function` that crosses HTTP.
- Assert the status code and the integer field. Do not assert generated ids unless the spec fixes them.
- Domain tests under `api/tests/domain/` import `domain` only. No `TestClient`.

Async, only when the production function is async and `TestClient` cannot drive it:

- `@pytest.mark.anyio`
- `httpx.AsyncClient` with `ASGITransport`
- Official: https://fastapi.tiangolo.com/advanced/async-tests/

Dependencies:

- Override with `app.dependency_overrides[original] = replacement`.
- Reset with `app.dependency_overrides = {}` at the end of the test, including on failure.
- Official: https://fastapi.tiangolo.com/advanced/testing-dependencies/

Command from `api/`: `pytest`. The plan writes the exact command, including any file filter.

## Do not add

A second web framework, an async test style for a synchronous route, or a new library, unless that task's References row is approved.

## References

| Item | Source |
|---|---|
| Bigger applications | https://fastapi.tiangolo.com/tutorial/bigger-applications/ |
| Testing | https://fastapi.tiangolo.com/tutorial/testing/ |
| Async tests | https://fastapi.tiangolo.com/advanced/async-tests/ |
| Dependency overrides | https://fastapi.tiangolo.com/advanced/testing-dependencies/ |

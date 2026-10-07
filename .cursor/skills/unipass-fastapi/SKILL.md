---
name: unipass-fastapi
description: FastAPI package layout and pytest for the UniPass Python API. Use when a plan names FastAPI. Domain code must not import FastAPI. HTTP tests use TestClient; async tests use AnyIO only when the route is async.
---

# FastAPI

Read `.cursor/rules/unipass-fastapi.mdc` and follow it.

Routers and Pydantic schemas stay in `api/app`. Formulas stay in `api/domain`. Tests stay in `api/tests` and use pytest as the official testing guide describes, including `dependency_overrides` cleared after each test.

Do not add packages until `PLAN.md` lists them and step 2 is approved.

## References

| Item | Source |
|---|---|
| Bigger applications | https://fastapi.tiangolo.com/tutorial/bigger-applications/ |
| Testing | https://fastapi.tiangolo.com/tutorial/testing/ |
| Async tests | https://fastapi.tiangolo.com/advanced/async-tests/ |
| Overrides | https://fastapi.tiangolo.com/advanced/testing-dependencies/ |

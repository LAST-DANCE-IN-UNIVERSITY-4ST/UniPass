---
name: unipass-plan
description: Step 2 of a UniPass Jira task. After the spec is approved, write PLAN.md and generate TEST.md cases only from that spec. Use when step 1 is approved and no code has been written. Do not invent expected numbers.
---

# Plan and test cases

Follow step 2 in `docs/agent/orchestrator.md`.

1. Read `docs/overview/` for this function, then the approved `SPECS.md`. If any Answer cell is empty, return to step 1.
2. Choose the one framework the spec requires. A formula has one backend. Next.js is the UI when the spec has a screen.
3. Write `PLAN.md`: functions, files, the scenario-test file, the unit-test file, the three `docs/overview/` paths from `unipass-graduation-report`, and the exact test command. If the task adds or changes an endpoint, add an "API docs" section as `unipass-api-docs` says (endpoints, tag, public or not, error codes, group, `docs/api/` files). If the task converts an entity to a response DTO, add a "Mapper" table (mapper file, method, source to target, the hand-written function it replaces) as `unipass-spring-boot` requires. Name the spec section for each item. Do not create the overview files yet.
4. Write `TEST.md` cases from those sections. Kind is `function` or `screen`. Expected values are copied from the spec, not calculated from a new assumption.
5. If price, fare, or allocation is in scope, include at least one of the locked cases: 8.595; bus hold/release; 216.585 + 83.415 = 300.000.
6. Fill `TEST.md` → Unit behaviors with `unipass-unit-test`: one row per business behavior, each with its oracle and the bug it catches. Design from the spec, never from code. A plan with a "Mapper" table adds one Unit behaviors row per mapper method.
7. If a case needs a missing number, add a question and stop. Do not pick the number.
8. A plan that drops, renames or moves a table or column needs a Question row answered by the human (schema change rule in `docs/agent/orchestrator.md`). If there is none, go back to step 1. List the doc entries the rule requires (domain doc log, overview page section, `DELIVERY.md` section) under the files in `PLAN.md`.
9. Do not create source files or test files.
10. Ask the user to confirm the plan and the cases. Stop until `approve 2` or `đồng ý bước 2`.

Load the matching convention skill so the file paths match it: `unipass-nextjs`, `unipass-fastapi`, or `unipass-spring-boot`.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| Next.js tests | https://nextjs.org/docs/app/guides/testing |
| FastAPI tests | https://fastapi.tiangolo.com/tutorial/testing/ |
| Spring Boot tests | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |

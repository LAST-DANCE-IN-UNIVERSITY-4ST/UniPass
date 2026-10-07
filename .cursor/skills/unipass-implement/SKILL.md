---
name: unipass-implement
description: Step 3 of a UniPass Jira task. Implement only the approved plan with clean-code boundaries and the framework convention the plan names. Use after approve 2. Do not run tests. After the diff, ask the human to read the code against the spec.
---

# Implement

Follow step 3 in `docs/agent/orchestrator.md`. Also follow `unipass-clean-code` and the framework skill named in `PLAN.md`.

1. Edit only the functions and files `PLAN.md` lists, excluding the test files reserved for step 4.
2. Keep the formula in the domain circle. Adapters translate.
3. Do not add a table outside P0. Do not change a locked number or formula.
4. Do not run pytest, Maven, Gradle, Vitest, Playwright, or `npm test`.
5. Summarize the diff. For each file, name the spec section the human should read it against.
6. Ask whether the code matches the spec, and ask permission to run tests.
7. Stop until `approve 3` or `đồng ý bước 3`.

## References

| Item | Source |
|---|---|
| Dependency Rule | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Process | `docs/agent/orchestrator.md` |

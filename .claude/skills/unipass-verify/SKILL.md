---
name: unipass-verify
description: Step 4 of a UniPass Jira task. After approve 3, run unipass-automation-test (T cases + TEST.md Result via test-report.mjs), then unit tests if PLAN requires, docs and review. Forbid KHỚP SPEC while any T is Chưa test, Lỗi chạy, or Không đạt.
---

# Verify

Follow step 4 in `docs/agent/orchestrator.md` and the test section of the framework rule the plan names. Encode unit tests with `unipass-unit-test`.
Execution Mode: **Inline execution only**, with one exception: at step 4 UniBot calls the review sub-agents `auto-review`, `auto-review-docs` and `auto-review-round2` one after another (`docs/agent/orchestrator.md`). They never ask the human, so UniBot asks for them. Spawn no other sub-agent.

1. Confirm `approve 3` is recorded. Otherwise stop.
2. Add the scenario tests that encode every `TEST.md` row. Use Vitest or Playwright for Next.js, `TestClient` or domain pytest for FastAPI, and plain JUnit or `@WebMvcTest` for Spring Boot, as that rule says.
3. Run the command in `PLAN.md`. Write pass or fail in the Result column.
4. On failure, fix production code inside the plan and run again. Do not edit the expected value or the spec.
5. When the generated cases pass, add the unit-test file from `PLAN.md`, one test per `TEST.md` Unit behaviors row, following `unipass-unit-test`. Domain unit tests boot no server. Run them and fill the Unit-test run table.
   - **Screens:** run `npm run build` in `frontend/` once, after both runs pass. If the human asks for a UI change during this step, set `"ui": "pending"`, stop running tests, and go back to `docs/agent/orchestrator.md` §Step 3a (fix, `npx tsc --noEmit` only, ask for `approve ui`). After the new `approve ui`, rerun only `npx eslint <changed files>` and `npx vitest related --run <changed files>`, update any test the change made stale, and run the full `npm test` and `npm run build` once before asking for `approve 4`.
6. **Generate documentation**: ONLY AFTER all test cases and unit tests pass, generate this function's documentation pages under `docs/overview/` (following `template.md` layout via `unipass-graduation-report`) and update thesis reports under `docs/report/`. If the task has endpoints, run the export in `unipass-api-docs` and regenerate `docs/api/`.
7. **Review chain**, in this order: (a) call sub-agent `auto-review` for `.vibe/<jira-key>/REVIEW.md`; (b) if it lists a code defect (Blocker or Major marked `Mã`), fix the code inside the plan files yourself, run the tests again and record them (at most three rounds), and ask the human every question under `Câu hỏi cho người`; (c) call `auto-review-docs` to update `docs/overview/`, section 6 and `docs/api/`; (d) call `auto-review-round2` for `.vibe/<jira-key>/REVIEW-2.md` and its `n/3` score, which does not block `approve 4`.
8. Fill overview chapter 3 from `TEST.md`. Run `unipass-review` and fill section 6. Use `KHỚP SPEC` only when every generated case and the unit-test run passed. Otherwise use `KHÔNG KHỚP`.
9. Report both runs and show the review. Ask the user to accept the result.
10. Stop until `approve 4` or `đồng ý bước 4`. Do not `git add`.

## References

| Item | Source |
|---|---|
| T automation + Result script | skill `unipass-automation-test`, `scripts/test-report.mjs` |
| Unit tests from behavior | `docs/agent/unit-test.md`, skill `unipass-unit-test` |
| Spring Boot testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Documentation template | `docs/overview/template.md` |
| UI change during step 4 | `docs/agent/orchestrator.md` §Step 3a |
| `vitest related` | https://vitest.dev/guide/cli |

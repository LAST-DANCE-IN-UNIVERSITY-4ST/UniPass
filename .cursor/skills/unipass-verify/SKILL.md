---
name: unipass-verify
description: Step 4 of a UniPass Jira task. After the human has read the code, run the generated test cases, then unit tests from the spec's behaviors, then fill the overview results and the spec review. Use only after approve 3. Do not change expected numbers to force a pass. Do not call the code a spec match unless every case passed.
---

# Verify

Follow step 4 in `docs/agent/orchestrator.md` and the test section of the framework rule the plan names. Encode unit tests with `unipass-unit-test`.

1. Confirm `approve 3` is recorded. Otherwise stop.
2. Add the scenario tests that encode every `TEST.md` row. Use Vitest or Playwright for Next.js, `TestClient` or domain pytest for FastAPI, and plain JUnit or `@WebMvcTest` for Spring Boot, as that rule says.
3. Run the command in `PLAN.md`. Write pass or fail in the Result column.
4. On failure, fix production code inside the plan and run again. Do not edit the expected value or the spec.
5. When the generated cases pass, add the unit-test file from `PLAN.md`, one test per `TEST.md` Unit behaviors row, following `unipass-unit-test`. Domain unit tests boot no server. Run them and fill the Unit-test run table.
6. Fill overview chapter 3 from `TEST.md`. Run `unipass-review` and fill section 6. Use `KHỚP SPEC` only when every generated case and the unit-test run passed. Otherwise use `KHÔNG KHỚP`.
7. Report both runs and show the review. Ask the user to accept the result.
8. Stop until `approve 4` or `đồng ý bước 4`. Do not `git add`.

## References

| Item | Source |
|---|---|
| Unit tests from behavior | `docs/agent/unit-test.md` |
| Next.js Vitest | https://nextjs.org/docs/app/guides/testing/vitest |
| Next.js Playwright | https://nextjs.org/docs/app/guides/testing/playwright |
| FastAPI testing | https://fastapi.tiangolo.com/tutorial/testing/ |
| Spring Boot testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |

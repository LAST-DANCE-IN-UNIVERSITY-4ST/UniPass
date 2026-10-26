---
name: unipass-unit-test
description: Design and write UniPass unit tests from business behavior, not from what the code returns. Use at step 2 to list unit behaviors in TEST.md and at step 4 to encode them in pytest, JUnit 5, or Vitest. Every expected number cites the spec. No snapshots, no recomputed formula, no private calls.
---

# Unit tests from behavior

Read and follow `docs/agent/unit-test.md`. The gate table in `docs/agent/orchestrator.md` still decides when a test may be written or run.

A test states what the business rule promises. It does not record what the code happens to return.

## Step 2 — design (no code exists yet)

1. Read the approved `SPECS.md`. For each rule, walk happy path, partitions, boundaries, state transitions, invariants, rejections, roles, money and units. Keep only what the spec states.
2. Add one row per behavior to `TEST.md` → **Unit behaviors**: Id (U1…), Spec section, Given, When, Then (observable), Oracle, Catches.
3. Every number in a row comes from `TEST.md`, `SPECS.md`, `docs/database/`, or a recorded human answer. If none gives it, add a question and go back to step 1.
4. A boundary whose side (inclusive or exclusive) is not stated is a question, not a row.
5. Remove a row whose Catches cell cannot name a concrete bug.

## Step 4 — encode (after `approve 3`, after the generated cases pass)

1. Write one test per U-row in the unit-test file `PLAN.md` names. The test name carries the U-id and the behavior.
2. Given / When / Then. Call only public surface. Assert the returned value, the domain error, the state left in a fake repository, the HTTP status and field, or the accessible text.
3. Expected values are literals with a citation comment (`# P0 §5.1`). Do not recompute the formula in the test. Do not paste run output. No snapshot or golden file.
4. Real domain objects first, in-memory fakes for repositories and the clock, mocks only at the framework seam the framework rule already uses. Time comes from a fixed clock.
5. No `if`, loop, or try in a test body. Use the framework's parameterization with an id per row.
6. Run the self-review list in `docs/agent/unit-test.md` §5 before running.
7. On failure: re-read the oracle, then fix the code inside `PLAN.md`. If the oracle is unclear, ask. Never edit the expected value to match the output, never skip a failing test.
8. Record the run in `TEST.md` → Unit-test run. Hand back to `unipass-verify` for the report and the stop.

Load the framework skill the plan names for setup and commands: `unipass-fastapi`, `unipass-spring-boot`, or `unipass-nextjs`.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/unit-test.md`, `docs/agent/orchestrator.md` |
| Unit testing (public APIs, state, behaviors, DAMP) | https://abseil.io/resources/swe-book/html/ch12.html |
| Test behavior, not implementation | https://testing.googleblog.com/2013/08/testing-on-toilet-test-behavior-not.html |
| Test Desiderata | https://testdesiderata.com/ |
| Testing Library principles | https://testing-library.com/docs/guiding-principles |

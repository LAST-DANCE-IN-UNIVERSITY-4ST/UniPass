---
paths:
  - "**/{tests,e2e,src/test}/**"
  - "**/*.test.{ts,tsx}"
  - "**/*.spec.ts"
  - "**/test_*.py"
  - "**/*Test.{java,kt}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Unit tests

Follow `docs/agent/unit-test.md` and the skill `unipass-unit-test`. The gate in `docs/agent/orchestrator.md` decides when a test may be written or run.

- One test, one behavior, one T-id or U-id from `TEST.md`. The name says the behavior.
- Every expected literal cites `TEST.md`, `SPECS.md`, `docs/database/`, or a recorded answer. No source, no test: ask.
- Do not recompute the formula in the test. Do not paste run output. No snapshot or golden file.
- Call public surface only. Assert the returned value, the domain error, the state in a fake repository, the HTTP status and field, or accessible text. Not internal call order.
- Real domain objects first, in-memory fakes for repositories and the clock, mocks only at the framework seam. Fixed clock, no sleep, no randomness.
- No `if`, loop, or try in a test body. Parameterize tables with an id per row.
- Money is integer VND, distance integer metres.
- A failing test is fixed in the code, or the oracle is questioned. Never change the expected value to match the output.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/unit-test.md` |
| Unit testing | https://abseil.io/resources/swe-book/html/ch12.html |
| Test Desiderata | https://testdesiderata.com/ |

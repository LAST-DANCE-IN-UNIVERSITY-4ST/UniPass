---
name: unipass-verify
description: Step 4 of a UniPass Jira task. After approve 3, run unipass-automation-test (T cases + TEST.md Result via test-report.mjs), then unit tests if PLAN requires, docs and review. Forbid KHỚP SPEC while any T is Chưa test, Lỗi chạy, or Không đạt.
---

# Verify

Follow step 4 in `docs/agent/orchestrator.md` and the framework rule the plan names.

Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

1. Confirm `approve 3` is recorded. Otherwise stop.
2. **Scenario automation (T):** run skill **`unipass-automation-test`** in **gate** mode — encode missing T tests, run BE∥FE from `PLAN.md`, fill Result with `node scripts/test-report.mjs <key> --write`. Labels: `Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy`.
3. **Unit (U):** if `PLAN.md` lists unit classes/files or a Unit behaviors table exists, encode/run with **`unipass-unit-test`** and fill **Unit-test run**. Skip only when PLAN explicitly has no unit work for this task.
4. On failure: follow the automation-test fix loop (≤3 rounds for test bugs). Production mismatches → `Không đạt`, do not edit Expected. Stop after three failed fix rounds and ask the human.
5. **Generate documentation** only when no T-row is `Chưa test`, `Lỗi chạy`, or `Không đạt`: `docs/overview/` (`unipass-overview-docs`), `docs/report/` if applicable, endpoints `unipass-api-docs` / `docs/api/`. Sync status in `docs/overview/00-muc-luc.md` and chapter 3 from `TEST.md`.
6. Run `unipass-review`, fill SPECS section 6. Write **`KHỚP SPEC`** only when review passes **and** T Results have no gate blockers (and required U runs passed). `Chờ người chạy` may remain but must appear in chapter 3.
7. Report and ask the user to accept. Stop until `approve 4` or `đồng ý bước 4`. Do not `git add`.

## References

| Item | Source |
|---|---|
| T automation + Result script | skill `unipass-automation-test`, `scripts/test-report.mjs` |
| Unit tests from behavior | `docs/agent/unit-test.md`, skill `unipass-unit-test` |
| Spring Boot testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Documentation template | `docs/overview/template.md` |

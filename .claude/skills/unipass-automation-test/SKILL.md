---
name: unipass-automation-test
description: Step 4 (and re-run) for UniPass T-cases. Encodes missing scenario tests, runs Spring+Vitest from PLAN.md, fills TEST.md Result via scripts/test-report.mjs. Vietnamese labels only. Called by unipass-verify; also re-run or --dev after approve 3. Use when encoding/running Generated cases or updating TEST.md Result.
---

# UniPass automation test (ca T)

Owns **Generated cases (T-ids)**: encode if missing, run BE+FE, fill `TEST.md` via **`scripts/test-report.mjs`**. Unit (U) → skill `unipass-unit-test`. Oracles: `docs/agent/unit-test.md`.

**Modes:** [references/run-modes.md](references/run-modes.md) — `gate` (default, from `unipass-verify`) | `rerun` | `dev` (after `approve 3`, no `DELIVERY.md`).

## Result labels (only these)

| Label | Meaning |
|---|---|
| `Đạt` | Có test mang mã T và assertion đúng Expected |
| `Không đạt` | Test chạy nhưng sai Expected (lỗi production) |
| `Lỗi chạy` | Không chạy được (biên dịch, môi trường, timeout, error) |
| `Chưa test` | Không có test mang mã T — ghi lý do ở **Bằng chứng** |
| `Chờ người chạy` | Ca thủ công hoặc SPECS cấm Playwright |

Empty Result is invalid after a run. Columns: **Result**, **Bằng chứng** (`Class#method` hoặc lệnh grep), **Lần chạy** (`dd/mm/yyyy` + short commit) — script thêm cột nếu thiếu.

## Workflow

1. Read `.vibe/<key>/TEST.md`, `PLAN.md`, `SPECS.md`.
2. Add missing T tests named in PLAN (Given/When/Then, id in name / `@DisplayName`).
3. Env: `.env`, PostgreSQL — [test-data-and-environment.md](references/test-data-and-environment.md).
4. Run **BE and FE in parallel** when PLAN lists both:
   - BE: `scripts/unipass.sh test <classes>` → `server/target/surefire-reports/`
   - FE Vitest: `cd frontend && npm run test:report` → `frontend/test-results/vitest.json`
5. **Playwright** when SPECS allows **and** this task has `frontend/e2e/**/*.spec.ts` (or PLAN lists e2e): `cd frontend && npm run test:e2e:report` → `frontend/test-results/playwright.json`. Else browser/manual → `Chờ người chạy`.
6. **Do not edit the Result table by hand.** Run:
   ```bash
   node scripts/test-report.mjs <jira-key> --write
   ```
7. Static/manual rows without a runner → script sets `Chờ người chạy`. Agent may append grep evidence into **Bằng chứng** only for those rows.
8. Fix loop — [references/fix-loop.md](references/fix-loop.md) (max **3** rounds; classify test vs production vs Expected).
9. Gate: **forbid** `KHỚP SPEC` / "Sẵn sàng dán" if any T is `Chưa test`, `Lỗi chạy`, or `Không đạt`. Then overview ch.3 + `00-muc-luc.md` from Results.
10. Chat: counts, blockers, regressions (`Đạt` → `Không đạt`), commands run. No `git add` unless deliver step.

## Commands

| Layer | Command |
|---|---|
| BE | `scripts/unipass.sh test ClassA,ClassB` |
| FE Vitest | `cd frontend && npm run test:report` |
| FE Playwright | `cd frontend && npm run test:e2e:report` |
| Fill TEST.md | `node scripts/test-report.mjs <KEY> --write` |
| Verify table | `node scripts/test-report.mjs <KEY> --check` |

`unipass.sh test` prints ≤30 lines — **always** use Surefire / Vitest / Playwright JSON + `test-report.mjs`, not log eyeballing.

## Playwright

Installed. Details: [playwright-e2e.md](references/playwright-e2e.md). Run only when SPECS allows and e2e specs exist for the task.

## Self-review

- [ ] `test-report.mjs` ran (`--write`); no hand-edited Result cells for automated rows
- [ ] No duplicate T-ids; orphans reported by script addressed or listed
- [ ] Fix loop ≤3; production fails left as `Không đạt` unless asked to fix
- [ ] Gate blockers empty before `KHỚP SPEC`

## References

| Topic | File |
|---|---|
| Modes gate / rerun / dev | [run-modes.md](references/run-modes.md) |
| Fix loop | [fix-loop.md](references/fix-loop.md) |
| Spring | [spring-integration.md](references/spring-integration.md) |
| Vitest | [nextjs-ui-tests.md](references/nextjs-ui-tests.md) |
| Playwright | [playwright-e2e.md](references/playwright-e2e.md) |
| Locators | [locator-strategy.md](references/locator-strategy.md) |
| Env | [test-data-and-environment.md](references/test-data-and-environment.md) |
| T-row design | [test-design-from-spec.md](references/test-design-from-spec.md) |
| POM / naming | [automation-principles.md](references/automation-principles.md) |
| Unit (U) | skill `unipass-unit-test` |

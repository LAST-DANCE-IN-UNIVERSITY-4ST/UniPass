---
name: unipass-automation-test
description: UniPass scenario/automation testing. Modes gate|rerun|dev fill .vibe TEST.md via test-report.mjs (step 4). Mode feature runs QA→TC md→approve tc→Playwright+evidenceShot red rings→fill docs/testing/TC-*.md. Use when encoding/running T-cases, or when the user asks auto test for a named feature.
---

# UniPass automation test

Owns **scenario / journey automation**:

| Mode | Deliverable | Fill results |
|---|---|---|
| **gate** / **dev** / **rerun** | Encode + run T from `.vibe/<key>/TEST.md` | `scripts/test-report.mjs` |
| **feature** | Discover code → QA → `docs/testing/TC-*.md` → Playwright | Agent writes Result + evidence links into that TC file |

Unit (U) → skill `unipass-unit-test`. Oracles: `docs/agent/unit-test.md`.

**Modes detail:** [references/run-modes.md](references/run-modes.md) · **Feature pipeline:** [references/feature-auto-mode.md](references/feature-auto-mode.md)

## Result labels (only these)

| Label | Meaning |
|---|---|
| `Đạt` | Có test mang mã T/S và assertion đúng Expected |
| `Không đạt` | Test chạy nhưng sai Expected (lỗi production) |
| `Lỗi chạy` | Không chạy được (biên dịch, môi trường, timeout, error) |
| `Chưa test` | Không có test mang mã đó — ghi lý do ở **Bằng chứng** |
| `Chờ người chạy` | Ca thủ công hoặc SPECS cấm Playwright |

Empty Result is invalid after a run.

---

## Mode `feature` (one prompt → full UI auto test)

**Trigger examples:**

```text
unipass-automation-test feature miễn giảm ưu tiên
Hãy thực hiện auto test cho chức năng mua vé
```

**Must run all phases** in [feature-auto-mode.md](references/feature-auto-mode.md):

| Phase | Do | Stop until |
|---|---|---|
| 0 Discover | Read overview/SRS/database + production code; summarize behavior with citations | — |
| 1 QA | Question table if unclear | Every **Answer** cell filled |
| 2 Gen TC | Write `docs/testing/TC-<slug>.md` (T/S rows, Result empty) | `approve tc` / `đồng ý TC` |
| 3 Gen script | `frontend/e2e/<slug>.spec.ts`; titles include ids; **`shotHighlighted` red rings** via `e2e/helpers/evidenceShot.ts` | — |
| 4 Run + fill | **`npm run test:e2e:headed:report`** (Chromium mở, slowMo 400 — bắt buộc trừ khi human xin headless / không có DISPLAY); fill Result / Bằng chứng / Lần chạy + PNG paths under `docs/testing/evidence/` | — |

Do **not** skip human verify of TCs. Do **not** invent Expected money. Do **not** claim UniBot `KHỚP SPEC` from this mode alone.

---

## Modes `gate` | `dev` | `rerun` (Jira task T-cases)

Called by `unipass-verify` after `approve 3`, or via `unipass-automation-test <KEY> [--dev|rerun]`.

### Workflow

1. Read `.vibe/<key>/TEST.md`, `PLAN.md`, `SPECS.md`.
2. Add missing T tests named in PLAN (Given/When/Then, id in name / `@DisplayName`).
3. Env: `.env`, PostgreSQL — [test-data-and-environment.md](references/test-data-and-environment.md).
4. Run **BE and FE in parallel** when PLAN lists both:
   - BE: `scripts/unipass.sh test <classes>` → `server/target/surefire-reports/`
   - FE Vitest: `cd frontend && npm run test:report` → `frontend/test-results/vitest.json`
5. **Playwright** when SPECS allows **and** this task has `frontend/e2e/**/*.spec.ts` (or PLAN lists e2e): `cd frontend && npm run test:e2e:report` → `frontend/test-results/playwright.json`. Prefer `shotHighlighted` for new UI evidence. Else browser/manual → `Chờ người chạy`.
6. **Do not edit the Result table by hand.** Run:
   ```bash
   node scripts/test-report.mjs <jira-key> --write
   ```
7. Static/manual rows without a runner → script sets `Chờ người chạy`. Agent may append grep evidence into **Bằng chứng** only for those rows.
8. Fix loop — [references/fix-loop.md](references/fix-loop.md) (max **3** rounds).
9. Gate: **forbid** `KHỚP SPEC` / "Sẵn sàng dán" if any T is `Chưa test`, `Lỗi chạy`, or `Không đạt`.
10. Chat: counts, blockers, regressions, commands run. No `git add` unless deliver step.

### Commands (gate family)

| Layer | Command |
|---|---|
| BE | `scripts/unipass.sh test ClassA,ClassB` |
| FE Vitest | `cd frontend && npm run test:report` |
| FE Playwright | `cd frontend && npm run test:e2e:report` |
| Fill TEST.md | `node scripts/test-report.mjs <KEY> --write` |
| Verify table | `node scripts/test-report.mjs <KEY> --check` |

`unipass.sh test` prints ≤30 lines — **always** use Surefire / Vitest / Playwright JSON + `test-report.mjs`, not log eyeballing.

---

## Playwright (all modes)

Installed. Details: [playwright-e2e.md](references/playwright-e2e.md).

- Evidence helper: `frontend/e2e/helpers/evidenceShot.ts` → `docs/testing/evidence/<id>-<timestamp>/`.
- **feature mode:** every UI assertion step that proves Expected must call `shotHighlighted` (red oval/rect) before the final assert when a screenshot is the deliverable.
- **feature mode Phase 4:** run `test:e2e:headed:report` so the human sees the browser; never silently headless.
- Run only when SPECS / Phase-1 answers allow browser automation.

## Self-review

### feature

- [ ] Behavior citations present; no guessed fares
- [ ] QA Answers complete before TC file
- [ ] Human said `approve tc` before writing `e2e/*.spec.ts`
- [ ] Spec titles include T/S ids; evidence PNGs with red rings linked in Bằng chứng
- [ ] Real journey: Phase 3 preflight bảng trap (CORS 3001, fundViaDocker, fraud model, /home, camera stub, deviceSeq, Mailpit) đã gắn **trước** lần chạy đầu
- [ ] Phase 4 used headed (`test:e2e:headed:report`) unless human asked headless / no display
- [ ] Every automated row has a Result label

### gate / dev / rerun

- [ ] `test-report.mjs` ran (`--write`); no hand-edited Result for automated rows
- [ ] No duplicate T-ids; orphans addressed
- [ ] Fix loop ≤3; production fails left as `Không đạt` unless asked to fix
- [ ] Gate blockers empty before `KHỚP SPEC`

## References

| Topic | File |
|---|---|
| Feature auto pipeline | [feature-auto-mode.md](references/feature-auto-mode.md) |
| Modes gate / rerun / dev / feature | [run-modes.md](references/run-modes.md) |
| Fix loop | [fix-loop.md](references/fix-loop.md) |
| Spring | [spring-integration.md](references/spring-integration.md) |
| Vitest | [nextjs-ui-tests.md](references/nextjs-ui-tests.md) |
| Playwright | [playwright-e2e.md](references/playwright-e2e.md) |
| Locators | [locator-strategy.md](references/locator-strategy.md) |
| Env | [test-data-and-environment.md](references/test-data-and-environment.md) |
| T-row design | [test-design-from-spec.md](references/test-design-from-spec.md) |
| POM / naming | [automation-principles.md](references/automation-principles.md) |
| Unit (U) | skill `unipass-unit-test` |

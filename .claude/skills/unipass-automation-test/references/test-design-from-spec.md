# Designing scenario cases (T-rows)

Step 2 (`unipass-plan`) writes **Generated cases**; this file guides what belongs in T vs manual vs static review.

## Generated cases table

Columns in `TEST.md`:

| Column | Meaning |
|---|---|
| Id | T1, T2, … |
| Spec section | traceability |
| Kind | `function` or `screen` |
| Input | Given + When (concise) |
| Expected | Then — observable only |
| Result | `Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy` — filled by `scripts/test-report.mjs` at step 4 |
| Bằng chứng | `Class#method` or grep command |
| Lần chạy | `dd/mm/yyyy` + short commit |

Derive rows from `SPECS.md` the same way unit behaviors derive from rules — happy path, partitions, boundaries, state transitions, rejections, roles, money (integer VND). If a number is missing, add a Question at step 1; do not invent.

## Kind `function` (automation)

Typical T-rows:

- Service method outcome + DB state
- HTTP status and response envelope
- Concurrent calls / idempotency
- Audit log presence/absence (assert via query, not log file tail in CI unless plan says so)
- **Static review row:** grep/read sources for forbidden patterns — Result holds command output, not necessarily a JUnit class

## Kind `screen` (automation)

Typical T-rows:

- User sees message, redirect, disabled button, list length — via Vitest + fake API
- Full journey across pages — Playwright when approved
- Backend-dependent visual check — manual README or Playwright with real stack

## Manual rows

When spec **excludes** Playwright or the case needs production-like ops the agent cannot run:

- Document numbered steps in `frontend/tests/e2e/README.md`
- Reference env (PostgreSQL, Mailpit, `.env`)
- Result = `Chờ người chạy` (never fake `Đạt`)

## Mapping T → code

| Kind | Default automation |
|---|---|
| function + service | `*ScenarioTest` |
| function + HTTP | `*HttpScenarioTest` or MockMvc in same class |
| function + static | grep/review evidence in Result |
| screen + component | Vitest in `frontend/tests/components/…` |
| screen + journey | Playwright `e2e/*.spec.ts` or manual README |

One T-row → one test method (or parameterized group with ids matching partitions in Expected).

## Locked figures

When spec references P0 fare examples (8.595, hold/release, 216.585 + 83.415 = 300.000), scenario tests **cite** literals from the spec — they do not re-derive formulas in test code.

## Unit behaviors (U)

Encoded and run by skill **`unipass-unit-test`** during `unipass-verify` when `PLAN.md` lists unit work — not by hand-editing T Result rows.

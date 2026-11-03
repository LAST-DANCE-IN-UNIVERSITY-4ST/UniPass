# unipass-automation-test

Ca **T** (scenario / Vitest / static): encode → chạy → điền `TEST.md` bằng `scripts/test-report.mjs`. Chi tiết: [`SKILL.md`](SKILL.md).

## Prompt

```text
unipass-automation-test UNI-28
```

Gate: `unipass-verify` gọi skill này sau `approve 3`. Re-run / dev: [references/run-modes.md](references/run-modes.md).

## Phases

| # | Action |
|---|---|
| 0 | Đọc SKILL, `TEST.md`, `PLAN.md`, `SPECS.md`, `docs/agent/unit-test.md` |
| 1 | Mode: `gate` cần approve 3; `dev` sau approve 3 không cần `DELIVERY.md`; `rerun` chỉ cần TEST+PLAN |
| 2 | Env (`.env`, Docker Postgres nếu có BE) |
| 3 | Viết test T còn thiếu (tên chứa T-id) |
| 4 | Chạy BE ∥ FE Vitest theo PLAN → Surefire + `npm run test:report` |
| 5 | Playwright nếu SPECS cho phép + có `e2e/*.spec.ts` → `npm run test:e2e:report` |
| 6 | `node scripts/test-report.mjs <KEY> --write` (không sửa bảng Result bằng tay) |
| 7 | Fix loop ≤3 — [fix-loop.md](references/fix-loop.md) |
| 8 | Self-review; chặn `KHỚP SPEC` nếu còn `Chưa test` / `Lỗi chạy` / `Không đạt` |
| 9 | Cập nhật overview ch.3 + `docs/overview/00-muc-luc.md`; U nếu PLAN có → `unipass-unit-test` |
| 10 | Báo cáo chat |

```mermaid
flowchart TD
  A[Invoke / unipass-verify] --> B[Mode + env]
  B --> C[Encode missing T]
  C --> D[BE parallel Vitest]
  D --> E{SPECS + e2e specs?}
  E -->|yes| P[Playwright report]
  E -->|no| F[test-report.mjs --write]
  P --> F
  F --> G{Blockers?}
  G -->|test bug ≤3| C
  G -->|production| H[Không đạt + báo]
  G -->|clean| I[Docs / KHỚP SPEC nếu gate]
```

## Labels

`Đạt` | `Không đạt` | `Lỗi chạy` | `Chưa test` | `Chờ người chạy` — không để trống Result sau khi chạy.

## Index

| Topic | File |
|---|---|
| Modes | [run-modes.md](references/run-modes.md) |
| Fix loop | [fix-loop.md](references/fix-loop.md) |
| Spring | [spring-integration.md](references/spring-integration.md) |
| Vitest | [nextjs-ui-tests.md](references/nextjs-ui-tests.md) |
| Playwright | [playwright-e2e.md](references/playwright-e2e.md) |
| Locators | [locator-strategy.md](references/locator-strategy.md) |
| Env | [test-data-and-environment.md](references/test-data-and-environment.md) |
| T design | [test-design-from-spec.md](references/test-design-from-spec.md) |
| POM | [automation-principles.md](references/automation-principles.md) |

Đồng bộ `.claude/skills/unipass-automation-test/` ≡ `.cursor/skills/unipass-automation-test/`.

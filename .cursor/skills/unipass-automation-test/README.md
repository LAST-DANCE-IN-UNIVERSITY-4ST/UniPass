# unipass-automation-test

Hướng dẫn cho người dùng (bước, prompt, `approve tc`, headed): [`docs/testing/README.md`](../../../docs/testing/README.md).

Hai họ chế độ:

| Họ | Prompt | Output |
|---|---|---|
| **feature** | `Hãy thực hiện auto test cho <chức năng>` | `docs/testing/TC-*.md` + `e2e/*.spec.ts` + evidence khoanh đỏ |
| **gate / dev / rerun** | `unipass-automation-test UNI-28` | Encode T → chạy → `test-report.mjs` ghi `.vibe/.../TEST.md` |

Chi tiết: [`SKILL.md`](SKILL.md).

## Prompt

```text
# Feature (đủ bước QA → TC → duyệt → script → chạy → điền kết quả)
unipass-automation-test feature mua vé liên thông
Hãy thực hiện auto test cho chức năng miễn giảm

# Gate / re-run
unipass-automation-test UNI-28
unipass-automation-test UNI-28 --dev
unipass-automation-test UNI-28 rerun
```

Gate: `unipass-verify` gọi skill này sau `approve 3`. Feature: độc lập UniBot; dừng ở QA và `approve tc`.

## Feature phases

| # | Action | Human |
|---|---|---|
| 0 | Đọc code + overview/SRS/database | — |
| 1 | Bảng QA nếu chưa rõ | Điền Answer |
| 2 | Gen `docs/testing/TC-<slug>.md` | `approve tc` / `đồng ý TC` |
| 3 | Gen `frontend/e2e/<slug>.spec.ts` + `shotHighlighted` | — |
| 4 | Chạy Playwright → điền Result + link PNG evidence | — |

```mermaid
flowchart TD
  A[Auto test chức năng X] --> B[Đọc code + docs]
  B --> C{QA?}
  C -->|cần| D[STOP — Answer]
  D --> E[Gen TC md]
  C -->|không| E
  E --> F[STOP — approve tc]
  F --> G[Gen spec.ts + evidenceShot]
  G --> H[Playwright]
  H --> I[Điền Result + evidence/]
```

## Gate phases

| # | Action |
|---|---|
| 0 | Đọc SKILL, `TEST.md`, `PLAN.md`, `SPECS.md` |
| 1 | Mode: `gate` / `dev` / `rerun` — [run-modes.md](references/run-modes.md) |
| 2 | Env |
| 3 | Viết test T còn thiếu |
| 4 | BE ∥ Vitest theo PLAN |
| 5 | Playwright nếu SPECS + có e2e |
| 6 | `node scripts/test-report.mjs <KEY> --write` |
| 7 | Fix loop ≤3 |
| 8 | Self-review; chặn `KHỚP SPEC` nếu còn blocker |

## Labels

`Đạt` | `Không đạt` | `Lỗi chạy` | `Chưa test` | `Chờ người chạy`

## Index

| Topic | File |
|---|---|
| Feature pipeline | [feature-auto-mode.md](references/feature-auto-mode.md) |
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

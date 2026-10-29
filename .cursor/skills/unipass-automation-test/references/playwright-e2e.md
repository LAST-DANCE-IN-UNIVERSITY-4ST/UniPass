# Playwright e2e (UniPass frontend)

`@playwright/test` is in `frontend/package.json`. Use only when **`SPECS.md` allows** browser automation. If SPECS forbids it (e.g. UNI-14 Q22), keep steps in `frontend/tests/e2e/README.md` → Result **`Chờ người chạy`**.

Official: https://nextjs.org/docs/app/guides/testing/playwright

## Layout

```text
frontend/
  playwright.config.ts
  e2e/
    README.md
    pages/           # optional POM
    <feature>.spec.ts
```

- One spec per screen/journey group from `TEST.md`.
- `baseURL` from config; `page.goto('/path')` relative.
- Every test title includes a **T-id** (`T7 …`).

## Commands

| Script | Use |
|---|---|
| `npm run test:e2e` | Headless Chromium |
| `npm run test:e2e:ui` | Interactive debug |
| `npm run test:e2e:report` | Same as e2e; writes `test-results/playwright.json` for `test-report.mjs` |

Start FE (`npm run dev`) first unless `webServer` is enabled in config. Real API journeys also need PostgreSQL + server (see [test-data-and-environment.md](test-data-and-environment.md)).

## When the skill runs Playwright

At gate / rerun / dev, after Vitest:

1. SPECS allows Playwright **and**
2. `frontend/e2e/**/*.spec.ts` exists for this task’s T-ids (or PLAN names e2e paths)

Then: `cd frontend && npm run test:e2e:report`. Otherwise do not invent e2e; mark browser rows `Chờ người chạy` if still manual.

Do not run Playwright in vibe step 3.

## Habits

- Viewport **1920×1080**; web-first asserts; **no** `waitForTimeout`.
- POM actions without asserts; asserts in the spec.
- Oracle: literals from Expected/spec — no fare math in the test.

```typescript
test('T7 successful login redirects to tickets', async ({ page }) => {
  await page.goto('/login');
  // … actions …
  await expect(page).toHaveURL(/\/tickets/);
});
```

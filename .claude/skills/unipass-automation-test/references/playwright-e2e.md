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
| `npm run test:e2e:headed` | Visible Chromium + slowMo 400 |
| `npm run test:e2e:headed:report` | **Feature default** — headed + JSON (`test-results/playwright.json`) |
| `npm run test:e2e:ui` | Interactive debug |
| `npm run test:e2e:report` | Headless + JSON — gate/CI only |

Start FE (`npm run dev`) first unless `webServer` is enabled in config. Real API journeys also need PostgreSQL + server (see [test-data-and-environment.md](test-data-and-environment.md)).

## When the skill runs Playwright

### gate / rerun / dev

After Vitest:

1. SPECS allows Playwright **and**
2. `frontend/e2e/**/*.spec.ts` exists for this task’s T-ids (or PLAN names e2e paths)

Then: `cd frontend && npm run test:e2e:report` (headless OK for gate/CI). Otherwise do not invent e2e; mark browser rows `Chờ người chạy` if still manual.

Do not run Playwright in vibe step 3.

### feature mode

After `approve tc`, the skill **writes** `e2e/<slug>.spec.ts` then **must** run headed so the human watches:

```bash
cd frontend && PLAYWRIGHT_BASE_URL=http://localhost:3001 npm run test:e2e:headed:report -- e2e/<slug>.spec.ts
```

Headless only if the human asks, or headed fails with no display — then ask once before falling back. Details: [feature-auto-mode.md](feature-auto-mode.md).

## Evidence (red ring screenshots)

Helper: `frontend/e2e/helpers/evidenceShot.ts` → PNG under `docs/testing/evidence/<caseId>-<timestamp>/`.

| API | Use |
|---|---|
| `createEvidenceRun(caseId)` | One folder per case / run |
| `shot(page, dir, step)` | Full-page PNG, no overlay |
| `shotHighlighted(page, dir, step, targets)` | Paint **red** oval/rect on locators, screenshot, then clear overlay |

**Required in `feature` mode** for each UI step that proves Expected (picker, confirm button, success toast, etc.). Link relative paths in the TC **Bằng chứng** column.

```typescript
import { createEvidenceRun, shotHighlighted } from './helpers/evidenceShot'

test('S1 buy monthly ticket succeeds', async ({ page }) => {
  const dir = createEvidenceRun('S1')
  await page.goto('/tickets')
  const month = page.getByRole('button', { name: /Vé tháng/i })
  await shotHighlighted(page, dir, '01-picker', [{ locator: month, shape: 'rect' }])
  await month.click()
  // … asserts from approved TC Expected …
})
```

## Habits

- Viewport **1920×1080**; web-first asserts; **no** `waitForTimeout` (except the paint wait inside `shotHighlighted`).
- POM actions without asserts; asserts in the spec.
- Oracle: literals from Expected/spec — no fare math in the test.

```typescript
test('T7 successful login redirects to tickets', async ({ page }) => {
  await page.goto('/login');
  // … actions …
  await expect(page).toHaveURL(/\/tickets/);
});
```

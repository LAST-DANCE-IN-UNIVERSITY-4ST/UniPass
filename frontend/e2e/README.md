# Playwright e2e (`frontend/e2e/`)

Automated browser tests for **T-ids** when `SPECS.md` allows Playwright.

- Config: `../playwright.config.ts`
- Commands: `npm run test:e2e`, `npm run test:e2e:ui`
- Report JSON (for `scripts/test-report.mjs`): `test-results/playwright.json`
- Put T-id in every test title, e.g. `test('T7 login redirects …', …)`
- Optional POM under `pages/`

Manual journeys (SPECS forbids Playwright, e.g. UNI-14 Q22) stay in `../tests/e2e/README.md` → Result `Chờ người chạy`.

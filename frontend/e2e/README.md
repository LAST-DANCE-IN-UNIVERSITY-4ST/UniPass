# Playwright e2e (`frontend/e2e/`)

Automated browser tests for **T-ids** when `SPECS.md` allows Playwright.

- Config: `../playwright.config.ts`
- Commands:
  - `npm run test:e2e` — headless
  - `npm run test:e2e:headed` — **mở Chrome, chậm 400ms/bước để xem thao tác**
  - `npm run test:e2e:ui` — Playwright UI mode
- Report JSON (for `scripts/test-report.mjs`): `test-results/playwright.json`
- Put T-id in every test title, e.g. `test('T7 login redirects …', …)`
- Optional POM under `pages/`
- Default `baseURL` = `http://localhost:3001` (Next hay lệch cổng khi 3000 bị chiếm). Override: `PLAYWRIGHT_BASE_URL=http://localhost:3000`

### Journey: mua vé + kích hoạt thẻ ảo

```bash
# Backend + FE đang chạy (SEED_WALLET_DEMO=true → pax02)
cd frontend
npm run test:e2e:headed -- e2e/ticket-buy-and-activate-card.spec.ts
```

Manual journeys (SPECS forbids Playwright, e.g. UNI-14 Q22) stay in `../tests/e2e/README.md` → Result `Chờ người chạy`.

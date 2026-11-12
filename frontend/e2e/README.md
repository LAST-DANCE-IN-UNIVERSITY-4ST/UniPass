# Playwright e2e (`frontend/e2e/`)

Automated browser tests for **T-ids** when `SPECS.md` allows Playwright.

- Config: `../playwright.config.ts`
- Commands:
  - `npm run test:e2e` — headless
  - `npm run test:e2e:headed` / `test:e2e:headed:report` — **mở Chrome, chậm 400ms/bước** (skill `feature` dùng cái này)
  - `npm run test:e2e:ui` — Playwright UI mode
- Report JSON (for `scripts/test-report.mjs`): `test-results/playwright.json` (cả headed lẫn headless)
- Put T-id in every test title, e.g. `test('T7 login redirects …', …)`
- Optional POM under `pages/`
- Default `baseURL` = `http://localhost:3001` (Next hay lệch cổng khi 3000 bị chiếm). Override: `PLAYWRIGHT_BASE_URL=http://localhost:3000`

### Journey: mua vé tháng + thẻ ảo + tap-in/out (client ∥ staff)

TC: `docs/testing/TC-mua-ve-the-ao-tap-in-out.md`. Spec: `e2e/mua-ve-the-ao-tap-in-out.spec.ts`.

Helpers đã “học” các trap (đừng gen lại từ đầu rồi mới vá):
`fundViaDocker` (nạp ví + seed fraud rule), `gateUi` (`reusePage` ALIGHT), `mailpit`, stub camera + unique `deviceSeq` trong spec, thẻ ảo tại `/home`.

```bash
# BE healthy (8080) + FE `npm run dev` (thường :3001). Mailpit :8025.
# CORS phải có http://localhost:3001. DIRECT top-up off → fixture SQL nạp ví.
cd frontend
PLAYWRIGHT_BASE_URL=http://localhost:3001 npm run test:e2e:headed:report -- e2e/mua-ve-the-ao-tap-in-out.spec.ts
# Evidence khoanh đỏ: docs/testing/evidence/S*-<timestamp>/
```

### Journey: mua vé + kích hoạt thẻ ảo

```bash
# Backend + FE đang chạy (SEED_WALLET_DEMO=true → pax02)
cd frontend
npm run test:e2e:headed -- e2e/ticket-buy-and-activate-card.spec.ts
```

Manual journeys (SPECS forbids Playwright, e.g. UNI-14 Q22) stay in `../tests/e2e/README.md` → Result `Chờ người chạy`.

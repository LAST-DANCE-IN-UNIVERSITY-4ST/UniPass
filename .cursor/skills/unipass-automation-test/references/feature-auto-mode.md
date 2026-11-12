# Feature auto mode (`feature`)

One prompt: auto-test a **named function/screen**, independent of UniBot step 4.

```text
unipass-automation-test feature <tên chức năng>
# or Vietnamese:
Hãy thực hiện auto test cho <chức năng>
```

This mode does **not** raise `agent-gate.json` / `approvedThrough`. It has its own two human stops: **QA answers** and **`approve tc`**.

## Pipeline (must follow in order)

```mermaid
flowchart TD
  A[Prompt: auto test chức năng X] --> B[Đọc code + docs/overview + SRS + database]
  B --> C{Còn mơ hồ?}
  C -->|yes| D[Bảng QA — Answer trống]
  D --> E[STOP — chờ human điền Answer]
  E --> F[Gen file TC markdown]
  C -->|no| F
  F --> G[STOP — chờ approve tc]
  G --> H[Gen Playwright spec.ts + dùng evidenceShot]
  H --> I[Chạy Playwright]
  I --> J[Điền Result + Bằng chứng + đường evidence vào TC]
```

### Phase 0 — Discover

1. Parse the feature name from the user message (route, screen, API domain).
2. Read, in order:
   - `docs/overview/` pages for that function (if any)
   - Matching `docs/specs/**`, `docs/database/**`
   - Production code under `frontend/src/**` and/or `server/**` that implements it
   - Existing `docs/testing/TC-*.md` and `frontend/e2e/*.spec.ts` to avoid duplicates
3. Write a short **Behavior summary** in chat (what the feature does, main actors, happy path). Every behavior sentence cites a path or Answer cell — never invent money/state rules.

### Phase 1 — QA (stop if needed)

If anything material is unclear (roles, preconditions, oracle, env accounts, whether Playwright is allowed on real API vs stub), write a Question table:

| Id | Docs / code checked | Question | Answer |
|---|---|---|---|
| Q1 | … | … | *(empty until human)* |

**STOP.** Do not generate the TC file until every Answer cell is filled (copy human words). If the human already answered in chat, copy into the table and continue.

### Phase 2 — Generate TCs

Create or update:

```text
docs/testing/TC-<slug>.md
```

Slug = kebab-case Vietnamese/English feature name, e.g. `TC-mien-giam-uu-tien.md`.

Required sections (same spirit as existing `TC-mua-ve-…`):

1. **Title + scope** (in / out)
2. **Flow analysis** (ASCII or mermaid)
3. **Preconditions (Given)**
4. **Generated cases** table(s) with columns:

| Id | Spec / nhánh | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|

- Ids: `T1…` (function/HTTP), `S1…` (screen/journey). Leave **Result** empty until Phase 4.
- Kind: `function` | `screen`
- Expected: observable only; cite locked figures from docs — do not recompute fares in the TC.
5. **Evidence note**: screenshots go under `docs/testing/evidence/<id>-<timestamp>/` via `shotHighlighted`.

**STOP** and ask the human to review the TC file. Accepted phrase:

- `approve tc` or `đồng ý TC`

Edits requested by the human → update the TC file, keep waiting (do not invent script yet).

### Phase 3 — Generate Playwright script

Only after `approve tc`:

1. Add `frontend/e2e/<slug>.spec.ts` (and optional `e2e/pages/*Page.ts` if locators repeat).
2. Every `test(…)` title **includes** the case id (`T1`, `S2`, …).
3. **Mandatory evidence** for each screen/journey case that asserts UI:
   - `createEvidenceRun('<id>')` from `frontend/e2e/helpers/evidenceShot.ts`
   - At key assertions, `shotHighlighted(page, dir, 'NN-step-name', [{ locator, shape: 'oval'|'rect' }])` so the PNG has a **red ring** on the control under test
   - **Default run is headed** so the human sees Chromium open (do not leave them guessing that tests are invisible): see Phase 4.
4. Locators: [locator-strategy.md](locator-strategy.md). No `waitForTimeout` except the tiny paint wait inside `shotHighlighted`.
5. Oracle: literals from the approved TC Expected column — no fare math in the spec.
6. Stub vs real API: follow Phase 1 answers; default stub passenger APIs when the TC does not require DB (see `helpers/passengerApi.ts`). Real journey needs `unipass start` + FE `npm run dev`.
7. **Real-journey preflight (bake into the first draft — do not discover mid-run):** if the TC uses real BE + register/login + wallet/ticket + gate paste QR, wire these **before** the first headed run. Reuse helpers under `frontend/e2e/helpers/` instead of reinventing.

| Trap (đã gặp) | Bake vào spec / env |
|---|---|
| FE thường `:3001`, BE CORS thiếu → register fail | `PLAYWRIGHT_BASE_URL=http://localhost:3001`; `.env` `CORS_ALLOWED_ORIGINS` có `:3001` |
| `PAYMENT_DIRECT_TOPUP_ENABLED=false` → không top-up API / seeder vé demo tắt | `creditWalletByEmail` (`fundViaDocker.ts`) sau khi account tồn tại |
| Thiếu `IMPOSSIBLE_TRAVEL_RULE` → ALIGHT 500 | `ensureImpossibleTravelFraudModel()` trong `beforeAll` |
| `/card` redirect → thẻ ảo ở `/home` | `page.goto("/home")` (MyCardPanel) |
| Camera `getUserMedia` treo headed | Stub `navigator.mediaDevices.getUserMedia` → ép GateTapPanel chế độ Dán mã |
| Idempotent `deviceId`+`deviceSeq` trong ngày → tap-in “pass” ảo / TAP_OUT_WITHOUT_IN | Route rewrite unique `deviceSeq`; ALIGHT `reusePage: true` (cùng session gate) |
| OTP đăng ký | Mailpit helper (`mailpit.ts`), không hard-code OTP |
| Chạy `npx playwright` từ repo root | Luôn `cd frontend && npm run test:e2e:…` (đúng `@playwright/test`) |

Fix-loop vẫn ≤3 cho **lỗi test mới** chưa có trong bảng trên. Lỗi production → `Không đạt`, không vá Expected.

Update the TC file header with the exact Playwright command and evidence folder convention.

### Phase 4 — Run + fill results

1. Ensure FE (and BE if real API) is up per [test-data-and-environment.md](test-data-and-environment.md).
2. **Always open the browser for the human** (mandatory in feature mode — not optional):

```bash
cd frontend && PLAYWRIGHT_BASE_URL=http://localhost:3001 npm run test:e2e:headed:report -- e2e/<slug>.spec.ts
```

- Uses `--headed` + `PW_HEADED_SLOW=400` so Chromium windows appear and clicks are watchable.
- Same `playwright.config.ts` JSON reporter → `test-results/playwright.json`.
- **Do not** run headless (`test:e2e` / `test:e2e:report`) in feature mode unless the human explicitly asks for headless, or headed fails with no display (`DISPLAY` / sandbox) — then tell the human, ask once, and only then fall back to headless.
- Tell the human in chat before the run: Chrome sẽ mở, đừng đóng cửa sổ giữa chừng.

3. Fill the TC markdown **Result** / **Bằng chứng** / **Lần chạy** for every automated row:

| Result | When |
|---|---|
| `Đạt` | Spec assertion passed; evidence PNG paths listed |
| `Không đạt` | Assertion failed (production defect) |
| `Lỗi chạy` | Timeout, compile, env |
| `Chưa test` | No matching `test()` for that id |
| `Chờ người chạy` | TC marked manual / SPECS forbids Playwright |

**Bằng chứng** for Playwright rows: `e2e/<slug>.spec.ts#<title>` plus relative links to PNGs, e.g. `evidence/S1-20261112-101500/02-picker.png`.

4. Fix loop ≤3 for **test bugs** only ([fix-loop.md](fix-loop.md)). Production fails stay `Không đạt` unless the human asks to fix product code (that is a different task / UniBot gate).

5. Chat report: counts, blockers, evidence folder paths. Do not `git commit`.

## Relation to gate mode

| | `feature` | `gate` / `dev` / `rerun` |
|---|---|---|
| Input | Feature name + code/docs | `.vibe/<key>/TEST.md` + PLAN |
| TC file | `docs/testing/TC-*.md` | `.vibe/<key>/TEST.md` |
| Human stops | QA answers, `approve tc` | UniBot `approve 3` (caller) |
| Fill script | Agent writes Result into TC md | `scripts/test-report.mjs --write` |
| Evidence red ring | **Required** for UI steps | Optional unless PLAN says so |

Do not claim UniBot step 4 / `KHỚP SPEC` from `feature` mode alone.

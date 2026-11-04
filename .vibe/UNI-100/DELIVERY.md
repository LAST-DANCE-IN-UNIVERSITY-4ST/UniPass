# DELIVERY — UNI-100

## 1. Tóm tắt

Luồng **Đo** đầy đủ nối **Thu**: API `POST /taps`, ghi `tblTapEvent`/`tblRide`, ví **hold tap-in / release tap-out** (bus + metro, Answer R1), `RideQueryImpl` thay stub, entitlement + fraud rule env, màn `/card` QR, `/gate` quẹt, `/fraud-alerts`, profile DOB. Follow-up 2026-11-03: security S1–S7 (`V23`/`V24`, fraud `FRAUD:VIEW` + paging, DOB lock, MapStruct network, ShareRatio trigger, `BUS_TOURIST`).

## 2. File đã stage

- Lần đầu (2026-11-02 sau `approve 4`): ~82 files task gốc — kiểm tra lịch sử stage.
- Follow-up security (2026-11-03, trước `approve 5`): ~30 paths staged — `V23`/`V24`, fraud/DOB/tap/network mapper, docs `01`–`03`/`07`, overview chương 2, `.vibe/UNI-100/*` (gồm `REVIEW-2.md`). Kiểm tra: `git diff --cached --stat`.

## 3. Commit message (đề xuất)

```text
UNI-100: tap/ride API, gate/card demo, security hold/fraud/DOB and BUS_TOURIST
```

## 4. Chạy / deploy

1. `docker compose up -d postgres`
2. Windows test: `.\scripts\unipass-test.ps1`
3. BE: load `.env`, `cd server`, `.\mvnw.cmd spring-boot:run`
4. FE: `cd frontend`, `npm run dev`
5. Staff seed + `SEED_STAFF_PASSWORD`; passenger demo `pax02@<domain>`

## 5. Biến môi trường (tên, không giá trị)

`POSTGRES_*`, `SEED_STAFF_*`, `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS`, `UNIPASS_RIDE_MAX_OPEN_HOURS`, `AI_RECOMMENDATION_SERVICE_URL`, `AI_RECOMMENDATION_TIMEOUT_MS`, `SEED_ENTITLEMENT_CATALOG`, `SEED_WALLET_DEMO`, `SEED_NETWORK_DEMO`

## 6. Kết quả test (bước 4)

- Maven: `TapRideScenarioTest`, `RideQueryScenarioTest`, `Ring1WaiverCalculatorTest` — **9 tests, 0 fail** (2026-11-02)
- `node scripts/test-report.mjs UNI-100 --write` — T1–T2, T4–T8 **Đạt**; T3 **Chờ người chạy**; U1–U2 **Đạt**; S1 **approve ui**
- `frontend`: `npm run build` **pass**

## 7. Thay đổi thiết kế cần báo team

- **Không** drop/rename cột P0.
- Flyway: giữ **`V21__ai_model_registry.sql`** (UNI-37, DB đã apply không đổi checksum). `tblRouteOperator` là **`V22__route_operator.sql`**. Không đổi số V21 đã chạy trên develop.
- **R1** ghi đè cách hiểu Q7 **b** trên metro ví (hold/release, không charge một lần tap-out) — ghi trong SPECS §6 và overview chương 2.
- **Q9 a:** `RouteKind` thêm `BUS_TOURIST` (`V24`, sửa CK) — ghi `docs/database/02` §7.
- **V23:** unique OPEN ride / ShareRatio trigger / `FRAUD:VIEW` / `RequiresEvidence` — ghi `07`/`02`/`01`/`03`.

## 8. REVIEW

- `.vibe/UNI-100/REVIEW.md`: bước 4 ghi `KHÔNG KHỚP` (trước fix); human **approve 4** phạm vi demo.
- `.vibe/UNI-100/REVIEW-2.md` (2026-11-03 cuối): **3/3**. S1–S7 + R2 `GATE:TAP` (`V25`) + R3 `EXIT_INFERRED` out-of-build + export `docs/api/do.md` + T3 Đạt demo.

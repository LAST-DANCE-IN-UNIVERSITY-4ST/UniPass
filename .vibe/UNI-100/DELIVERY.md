# DELIVERY — UNI-100

## 1. Tóm tắt

Luồng **Đo** đầy đủ nối **Thu**: API `POST /taps`, ghi `tblTapEvent`/`tblRide`, ví **hold tap-in / release tap-out** (bus + metro, Answer R1), `RideQueryImpl` thay stub, entitlement + fraud rule env, màn `/card` QR, `/gate` quẹt, `/fraud-alerts`, profile DOB. Không migration task; sửa trùng Flyway `V22__ai_model_registry.sql`; script Windows `scripts/unipass-test.ps1`.

## 2. File đã stage

**82 files**, ~3210 insertions (2026-11-02 sau `approve 4`): mã BE/FE task, test `server/src/test/java/vn/unipass/ride/*`, `Ring1WaiverCalculatorTest`, `docs/overview/**/uni-100-tap-ride.md`, `docs/overview/00-muc-luc.md`, `README.md`, `scripts/unipass-test.ps1`, Flyway `V22__ai_model_registry.sql`, toàn bộ `.vibe/UNI-100/`. Kiểm tra: `git diff --cached --stat`.

## 3. Commit message (đề xuất)

```text
UNI-100: tap/ride API, gate and card demo, hold-release wallet taps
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
- Đổi số Flyway: `V21__ai_model_registry.sql` → **`V22__ai_model_registry.sql`** (tránh trùng `V21__route_operator.sql`). DB dev đã migrate V21 cũ cần `flyway repair` hoặc DB sạch.
- **R1** ghi đè cách hiểu Q7 **b** trên metro ví (hold/release, không charge một lần tap-out) — ghi trong SPECS §6 và overview chương 2.

## 8. REVIEW

- `.vibe/UNI-100/REVIEW.md`: `KHÔNG KHỚP` (T3 thủ công, T4/T7 oracle, EXIT_INFERRED, `@PreAuthorize` staff) — human vẫn **approve 4** với phạm vi demo.

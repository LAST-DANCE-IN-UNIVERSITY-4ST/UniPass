Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: `.vibe/UNI-100/TEST.md`, `PLAN.md`

# Chương 3 — Cài đặt và thử nghiệm: Tap/ride (UNI-100)

## 3.1 Kiến trúc triển khai

BE: `TapServiceImpl`, controllers tap/fraud/profile, `EntitlementCatalogSeeder`. FE: `GateTapPanel`, `MyCardPanel`, fraud list, profile DOB.

## 3.2 API

`POST /taps`, `GET /fraud-alerts`, `PATCH /passengers/me/profile`. OpenAPI export tại bước 4 khi server demo chạy (`scripts/export-openapi.mjs`).

## 3.3 Giao diện

`/card` QR 30s; `/gate` chọn ngữ cảnh + quẹt; `/fraud-alerts` danh sách staff; profile cập nhật ngày sinh. UI đã `approve ui` 2026-11-02.

## 3.4 Test cases (Maven + Vitest)

| Id | Kết quả | Ghi chú |
|---|---|---|
| T1 | Đạt | Bus 6 km, fare 5.700, hold + release |
| T2 | Đạt | Chỉ tap-in, không FARE_RELEASE |
| T3 | Chờ người chạy | Vé tháng — demo thủ công UNI-31 |
| T4 | Đạt | Oracle Ring1 waiver (calculator) |
| T5 | Đạt | Replay deviceSeq |
| T6 | Đạt | Metro net 8.595 VND |
| T7 | Đạt | RideQuery cửa sổ rỗng |
| T8 | Đạt | Fraud IMPOSSIBLE_TRAVEL |
| U1–U2 | Đạt | `Ring1WaiverCalculatorTest` |
| S1 | Đạt | `approve ui` — GateTapPanel gọi POST `/taps` |

Lệnh BE (Windows): `.\scripts\unipass-test.ps1 -TestClasses "TapRideScenarioTest,RideQueryScenarioTest,Ring1WaiverCalculatorTest"`.

## 3.5 Kết quả

`npm run build` frontend pass; Maven scenario 9 tests pass (2026-11-02).

**Kết đoạn.** Số khóa T1/T6 khớp spec; T3 ngoài automation theo Q4 a.

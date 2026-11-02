# Session: UNI-100

| Field | Value |
|---|---|
| Jira key | UNI-100 |
| Title | Module Đo (Bảo): luồng quẹt–chuyến–Entitlement–RideQuery, nối Thu (Tuấn Anh), BE + FE |
| Opened | 2026-11-02T19:45:00+07:00 |
| Status | awaiting-5 |
| Mode | auto |
| Requested by | Bảo (human) |
| Done means | Demo §4 chạy được: QR → quẹt lên/xuống → ví/hold/release hoặc vé tháng → RideQuery cho phân bổ DTi; không migration mới; không Playwright (theo yêu cầu human) |

## Lifecycle

| When (ISO) | Step | Action |
|---|---|---|
| 2026-11-02T19:45:00+07:00 | 0 | Open task UNI-100; set agent-gate.json |
| 2026-11-02T19:50:00+07:00 | 1 | Wrote SPECS.md; awaiting answers + approve 1 |
| 2026-11-02T20:30:00+07:00 | 3a | Human approve ui; i18n OK; design tokens OK; eslint scoped OK on UNI-100 FE |
| 2026-11-02T20:30:00+07:00 | 3 | Static review; awaiting approve 3 |
| 2026-11-02T20:35:00+07:00 | 3 | Human R1: hold tap-in, release tap-out (bus+metro); approve 3 |
| 2026-11-02T20:35:00+07:00 | 4 | R1 coded; tests added; Maven needs .env Postgres locally |
| 2026-11-02T21:02:00+07:00 | 4 | test-report T1–T8; overview docs; auto-review REVIEW.md; human approve 4 |
| 2026-11-02T21:02:00+07:00 | 5 | DELIVERY.md; git stage 82 files; awaiting approve 5 |

## Source search

| Topic | Where read | Outcome |
|---|---|---|
| Hợp đồng Đo–Thu | `docs/specs/architecture/03-giao-dien-module.md`, `.vibe/UNI-58/SPECS.md` | Dùng Answer UNI-58 làm baseline |
| SRS Đo | `docs/specs/bao/srs-07`, `srs-03`, `srs-10b`, `00-module-do.md` | UP-RIDE-01..09, UP-PAX-03, UP-AI-03 |
| DB P0 | `V10__tap_ride.sql`, `V05__passenger.sql`, `V12__ai_idempotency.sql` | Bảng đã có; chưa có entity/service Java cho tap/ride |
| Code Thu sẵn | `RideWalletServiceImpl`, `NetworkQueryImpl`, `FareMediumService`, `TicketLifecycleServiceImpl`, `PassAllocationServiceImpl` + `NotConnectedRideQuery` | Thu chờ `RideQuery` + tap gọi Wallet/Lifecycle |
| FE sẵn | `gate/` (UNI-71 form), `card/` placeholder, `fraud-alerts/` placeholder | Cần màn QR + quẹt + (tuỳ Q) cảnh báo |
| Demo | `docs/specs/architecture/02-cong-nghe-va-demo.md` §4 | Ô dán QR; vé tháng; buýt/metro |

## References

| Name | Kind | URL / path | Asked user | Decision |
|---|---|---|---|---|
| (không thêm thư viện mới trừ Answer) | | | | Chờ approve 1 |

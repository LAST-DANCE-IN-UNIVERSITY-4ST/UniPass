Trạng thái dán: Chờ approve 4
Phân hệ / Module: Thu (Collect) - Tuấn Anh; Đo (Bảo) cho phần quét AFC
Người phụ trách: Tuấn Anh; Bảo — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: `.vibe/UNI-89/TEST.md`, `PLAN.md`, `REVIEW.md`

# Chương 3 — Cài đặt và thử nghiệm: tính năng phía hành khách (UNI-89)

## 3.1 Kiến trúc

Backend `server/src/main/java/vn/unipass/` (migration V42 `tblTapAttempt`, `TapAttemptRecorder`, `TapAttemptJdbcRepository`; dashboard: `StaffAnalyticsController`, `StaffAnalyticsService` và `Impl`, `StaffAnalyticsJdbcRepository`, bốn record trong `dto/response/dashboard`): `SpendingSummaryController`, `SpendingSummaryService` và `SpendingSummaryServiceImpl`, `SpendingPeriodCalculator` (quy tắc kỳ thuần), `SpendingSummaryJdbcRepository`, `SpendingSummaryResponse`; thêm `heldAmountVnd` vào `RideHistoryResponse` (qua MapStruct) và bộ lọc `routeId` cho `GET /rides/mine`.
Frontend `frontend/src/`: `features/spending/`, `features/wallet/` (sao kê và trang bill), `features/ride/lib/journeySimulation.ts`, `features/gate/` (`GateKiosk`, `deviceSeq`, `tapOutcome`, `beep`).

## 3.2 Server API

| Endpoint | Ghi chú |
|---|---|
| `GET /wallets/{transitAccountId}/spending-summary` | Mới; 400 `INVALID_KEY`, 403 `UNAUTHORIZED`, 404 `WALLET_NOT_FOUND` |
| `GET /rides/mine` | Thêm `heldAmountVnd` và tham số `routeId` |
| `GET /dashboard/overview`, `/journeys`, `/journeys/{rideId}`, `/tap-events`, `/exceptions` | Mới (quyền `RIDE:READ` hoặc `GATE:TAP`); nhân viên đơn vị bị khóa theo phương tiện; 400 `INVALID_KEY`, 404 `RIDE_NOT_FOUND` |

Tài liệu OpenAPI xuất lại bằng `scripts/unipass.sh docs`, kết quả `check=ok`.

## 3.3 Client UI

`/spending`, `/wallet` (danh sách) và `/wallet/transactions/{id}` (bill), thẻ vé `/card` (tạm giữ), bản đồ chuyến, `/gate` (màn quét). Đã qua `approve ui`.

## 3.4 Kiểm thử

Lệnh và kết quả đầy đủ trong `.vibe/UNI-89/TEST.md`. Tóm tắt:

| Nhóm | Ca | Kết quả |
|---|---|---|
| Ghi nhận quẹt bị từ chối (`tblTapAttempt`) | T110–T114, T108 | Đạt |
| Quẹt thẻ (luật khóa: hold 9.750, hoàn 4.050, cước 5.700, metro 8.595) | T1–T14 | Đạt, trừ T3 một phần: ca UNI-100 T6 lỗi có sẵn (xem dưới); T8 bỏ vì không có nguồn |
| Thống kê chi tiêu backend (332.920 = 5.700 + 27.220 + 300.000) | T20–T32 | Đạt |
| Màn hình hành khách | T40–T51, T60–T68, T70 | Đạt |
| Màn quét AFC | T80–T85 | Đạt |
| Màn quét AFC, số thiết bị theo QR (G1) | T86 | Chưa xác nhận chạy |
| Dashboard nhân viên backend (42.670 = 5.700 + 8.595 + 18.625 + 9.750) | T90–T99, U30–U35 | Đạt |
| Dashboard nhân viên màn hình | T100–T107, U20–U26 | Đạt |
| Đơn vị | U1–U17 | Đạt |
| Chưa tự động hóa | T52, T69 (màn 360 px) | Chưa test; cần kiểm tay trên điện thoại |

Các lỗi có sẵn không do UNI-89: 14 test ở 9 file frontend (cùng lỗi trên bản sạch của HEAD) và ca UNI-100 T6 của backend (không tìm thấy ga `METRO_G01`, chưa xác định nguyên nhân).

## 3.5 Giao diện kết quả

Hành khách thấy tạm giữ trên thẻ, hành trình mô phỏng, sao kê gom theo ngày và bill chi tiết, và màn thống kê chi tiêu có bộ lọc. Nhân viên có màn quét AFC dạng cổng với công tắc máy vào/máy ra, và trang `/dashboard` bốn tab với thẻ "Quẹt bị từ chối" lấy từ `tblTapAttempt`.

**Kết đoạn.** Trạng thái chờ `approve 4`; còn T52 và T69 cần kiểm tay. Mở theo REVIEW: D6 (CSV cắt không báo), D10, D11, D12, F4.

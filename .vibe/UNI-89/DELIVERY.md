# DELIVERY — UNI-89

Rà soát và bổ sung tính năng phía hành khách; làm lại màn quét AFC mô phỏng và dashboard thống kê quẹt cho nhân viên.

## 1. Tóm tắt

| Nhóm | Nội dung |
|---|---|
| Hành khách | Thống kê chi tiêu `/spending` (lọc kỳ, phương tiện, tuyến; so kỳ trước; biểu đồ; theo tuyến; danh sách chuyến và mua vé; CSV). Sao kê ví gom theo ngày và trang bill `/wallet/transactions/{id}`. Bản đồ chuyến mô phỏng (có nhãn "vị trí ước tính"). "Tạm giữ" trên thẻ vé. Ghi chú chuyến tự đóng trong chi tiết chuyến |
| Màn quét AFC `/gate` | Công tắc Máy vào/Máy ra do nhân viên bật, khối trạng thái lớn tự về chờ, âm báo, số thứ tự thiết bị lấy từ đồng hồ và chỉ gắn với đúng một lần quẹt |
| Dashboard nhân viên | `/dashboard`: bộ lọc dùng chung, 8 chỉ số so kỳ trước, bốn tab (Tổng quan, Chuyến đi, Giao dịch quẹt, Cần kiểm tra), ngăn chi tiết chuyến, CSV |
| Backend | `GET /wallets/{id}/spending-summary`; `GET /dashboard/overview`, `/journeys`, `/journeys/{rideId}`, `/tap-events`, `/exceptions`; `heldAmountVnd` và `routeId` trên `GET /rides/mine`; `ErrorCode.RIDE_NOT_FOUND` |
| **Đổi lược đồ** | Bảng mới `tblTapAttempt` (migration **V42**), vào nhóm P0, ghi lượt quẹt bị từ chối. `TapService.processTap` bọc `try/catch AppException`; logic giữ tiền, hoàn tiền, cước không đổi |

Không có thư viện mới (`recharts`, `leaflet`, `antd`, `dayjs` đã có). Các phần chưa làm (ghi "designed, not built"): lưu bộ lọc, thời gian thực, báo cáo định kỳ, dự báo, xuất PDF và Excel, chuyển tuyến và chặng, trạng thái xử lý bất thường, `TapPolicy`, tìm hành trình bus + metro, tra soát, cảnh báo số dư thấp.

## 2. Việc người dùng cần làm trước khi commit

| Việc | Ghi chú |
|---|---|
| Xem lại `frontend/.env.example` | Có thay đổi trong cây làm việc (thêm `NEXT_PUBLIC_JOURNEY_SECONDS_PER_STAGE`); UniBot không đọc được thư mục này nên không kiểm nội dung. Chỉ được chứa tên biến và giá trị mẫu, không bí mật |
| Cho chủ bảng (Bảo) xem nhật ký thay đổi | `docs/database/07-afc-events-rides.md` §4.2b và "Nhật ký thay đổi thiết kế" (`tblTapAttempt`) |
| File không thuộc task | `assets/[ĐỒ ÁN] - Hệ Thống Tuyển Dụng Thông Minh.pdf` không được stage |
| `docs/de-xuat-flow-tap-in-tap-out.md` | Đã stage vì SPECS (Q7) trích dẫn; bỏ stage nếu không muốn commit |

## 3. Biến môi trường (chỉ tên)

| Tên | Nơi dùng | Ghi chú |
|---|---|---|
| `NEXT_PUBLIC_JOURNEY_SECONDS_PER_STAGE` | `frontend/.env.example` | Số giây mô phỏng mỗi chặng giữa hai trạm; mặc định 5 nếu thiếu hoặc không hợp lệ |

Backend: không thêm biến mới (kỳ quá hạn dùng `unipass.ride.max-open-hours` sẵn có).

## 4. Các bước triển khai

1. Chạy server: Flyway tự áp dụng **V42__tap_attempt.sql** (bảng `tblTapAttempt`).
2. Frontend: `cd frontend && npm run build` rồi chạy như thường lệ.
3. Tài liệu API đã xuất lại (`docs/api/`, `scripts/unipass.sh docs` → `check=ok`).

## 5. Kết quả kiểm tra

| Lệnh | Kết quả |
|---|---|
| `unipass test TapRideScenarioTest,StaffAnalyticsRepositoryScenarioTest,StaffAnalyticsServiceImplTest,RideWalletScenarioTest,NotificationRideScenarioTest` | 54 test, đạt 53; lỗi duy nhất là UNI-100 T6 (có sẵn, không tìm thấy ga `METRO_G01`, chưa xác định nguyên nhân) |
| `unipass test SpendingSummaryScenarioTest,SpendingPeriodCalculatorTest,SpendingSummaryResponseTest,RideHistoryScenarioTest` | Đạt hết |
| `cd frontend && npx vitest run` (toàn bộ) | 506 test: 492 đạt, 14 lỗi ở 9 file (LoginForm, EntitlementApplyForm, EntitlementReviewPanel, NotificationBell, NotificationInbox, RecommendationCard, WalletTopUpForm, demoStaffEmails, navConfig); cùng 14 lỗi trên bản sạch của HEAD nên không do UNI-89. Các file của UNI-89 đạt hết (sau đó thêm U27, U28 CSV và giới hạn 366 ngày, đạt) |
| `npx tsc --noEmit`, `check-i18n` | Sạch / OK |
| `scripts/unipass.sh docs` | `check=ok` |

Chưa tự động hóa: T52, T69 (bố cục 360 px, cần kiểm tay trên điện thoại).

## 6. Rà soát

`REVIEW.md` (vòng 1 lần hai: KHÔNG KHỚP vì D1, G1 Major, đã sửa), `REVIEW-2.md` (1/3, không Blocker hay Major). Rủi ro chấp nhận: tổ chức khác ngoài Transeco, Metro, FMC/nhà vận hành liên thông cũng thấy toàn mạng ở dashboard (R4); lượt quẹt bị từ chối không xác định được tuyến không hiện cho nhân viên Transeco hoặc Metro; lượt gửi lại được đếm nhiều lần.

## 7. Commit message đề xuất

```
UNI-89: passenger statistics, wallet bill, simulated AFC gate and staff tap dashboard
```

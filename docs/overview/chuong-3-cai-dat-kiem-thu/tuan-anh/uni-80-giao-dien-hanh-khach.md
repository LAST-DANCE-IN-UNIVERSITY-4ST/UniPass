Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-80
Nguồn tham chiếu: `.vibe/UNI-80/SPECS.md`, `.vibe/UNI-80/PLAN.md`, `.vibe/UNI-80/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm giao diện hành khách

## 3.1. Kiến trúc

Website: Next.js App Router, Ant Design, Tailwind CSS, strict TypeScript, Zustand. Backend: Spring Boot 3.4, Java 21. PostgreSQL 16. Không thêm migration, không thêm thư viện, không đổi công thức giá.

## 3.2. Cài đặt phía server

- **Sổ cái.** `GET /wallets/{id}/ledger` nhận thêm `category` (`TOPUP`, `SPEND`, `REFUND`). `LedgerCategoryRules` (hàm thuần trong `service.calculator`) quyết định thẻ nào thuộc chip nào. Khoảng ngày ngược trả 400 `INVALID_KEY`.
- **Số dư.** `WalletBalanceResponse` có thêm `topUpChannel` (`TopUpChannel`: `GATEWAY_SANDBOX`, `GATEWAY_LIVE`, `DIRECT_DEMO`, `NONE`).
- **Kết quả nạp tiền.** `GET /payments/zalopay/return` trả `TopUpReturnResponse` (trạng thái, số tiền, mã đơn, hạn, cờ sandbox), không có mã thanh toán hay mã ví. Hỏi ZaloPay tối đa một lần mỗi 2 giây cho mỗi đơn; bộ nhớ trong một tiến trình, ghi rõ giới hạn một máy chủ.
- **Lịch sử chuyến.** Xem `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-80-loc-lich-su-chuyen-di.md`.
- **Biên lai nạp tiền.** `TopUpReturnResponse` có thêm `paidAt`. Trang kết quả in giờ thanh toán thật theo `paidAt`, số dư ghi nhãn "Số dư hiện tại" (đọc lúc mở biên lai, không phải số dư tại thời điểm nạp). Dòng "Phí giao dịch: Miễn phí" đã bỏ khỏi biên lai và PDF vì không có nguồn nào nói phí nạp bằng 0. `docs/api` đã sinh lại, `check=ok`.
- **Đã có từ UNI-79 (commit `f923980`).** Cộng ví khi callback ZaloPay đến sau khi đơn bị chốt thất bại, kiểm `app_id`, gửi `expire_duration_seconds`, chốt chặn địa chỉ sandbox.

## 3.3. Cài đặt phía client

| Việc | File chính |
|---|---|
| Menu 5 mục, icon riêng | `components/layout/navConfig.ts`, `BottomNav.tsx` |
| Tiêu đề gọn | `components/layout/PageHero.tsx` (`compact`, `hideBreadcrumb`) |
| Trang chủ | `app/(dashboard)/home`, `features/home/components/PassengerHome.tsx`, `features/card/components/MyCardPanel.tsx` |
| Vé | `features/tickets/components/TicketsScreen.tsx`, `MyTicketsList.tsx`, `lib/ticketGrouping.ts` |
| Ví | `features/wallet/components/WalletPanel.tsx`, `WalletTopUpForm.tsx`, `QuickAmountChips.tsx`, `LedgerCategoryChips.tsx`, `TopUpResultPanel.tsx`, `TopUpReceipt.tsx`, `lib/topUpReceiptPdf.ts` |
| Chuyến đi | `app/(dashboard)/trips`, `features/trips/components/*`, `features/ride/components/RideHistoryFilters.tsx`, `features/ride/lib/rideFilter.ts` |
| Chuyển hướng đường dẫn cũ | `app/(dashboard)/card`, `history`, `recommendations` |

Biên lai PDF dùng `pdfmake` đã được duyệt ở UNI-78. Ngày giờ hiển thị theo `dd/MM/yyyy HH:mm` giờ Việt Nam. Số tiền chỉ là số nguyên đồng backend trả; giao diện không tính giá.

## 3.4. Chạy thử nghiệm

Môi trường: Linux, JDK 21, PostgreSQL 16 bằng Docker, Node 20, Chromium 1208 cho Playwright. Chi tiết lệnh và kết quả từng ca ở `.vibe/UNI-80/TEST.md`.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Sổ cái | T1–T9 | Khoảng ngày ngược 400; chip nạp, chi tiêu, hoàn; thẻ chuyến không bị tách; trang rỗng; kẹp phân trang; phân quyền 403 và 404 | Đạt |
| Lịch sử chuyến | T10–T16 | Ngày theo giờ Việt Nam, loại xe, tìm 4 trường, `%` và `_`, độ dài chữ, chuyến đang mở, không lộ chuyến người khác | Đạt |
| Nạp tiền qua cổng | T17, T18, T20, T21, T23, T24–T26 | Callback sau hết hạn cộng một lần; lặp trả 2; sai `app_id`, sai MAC, lệch số tiền bị từ chối; đơn sống 960 giây; `/return` gọn và giới hạn tốc độ | Đạt |
| Địa chỉ cổng | T27 | Địa chỉ giả mạo không qua | Đạt |
| Kênh nạp | T31 | Cổng thắng, sau đó nạp trực tiếp, nếu không thì `NONE` | Đạt |
| Vé của tôi | T29 | Hai ca: danh sách theo trạng thái, trang rỗng | Đạt |
| Đơn vị (frontend) | U4–U10 | Nhóm vé và đếm ngược, bộ lọc chuyến, biên lai PDF, menu, trang đích | Đạt |
| Playwright | S3, S7, S8, S13 | Đường dẫn cũ, nạp tiền với PIN, trang kết quả, bộ lọc | 5 ca đạt |

Hồi quy số khoá: 8.595, 18.625, 4.000 và 216.585 + 83.415 = 300.000 đạt ở các bộ kiểm giá và phân bổ. Riêng `TapRideScenarioTest.T6` lỗi do mã ga đổi ở UNI-79. Danh sách lỗi không thuộc UNI-80 nằm ở `TEST.md`.

Rủi ro đã biết, chưa sửa: sổ cái tải toàn bộ dòng của một tài khoản rồi cắt trang trong bộ nhớ (cần để gộp hold và release một thẻ). Một tài khoản có rất nhiều dòng sẽ chậm; cần truy vấn phân trang ở cơ sở dữ liệu khi lên sản xuất.

## 3.5. Kết quả rà soát và việc còn mở

Kết luận của `auto-review` (vòng 1) là `KHÔNG KHỚP`: còn ô Result chưa đạt (T22 chưa có ca vì cổng giả luôn chấp nhận đơn; S10 và S12 chưa chụp lại; S15 chưa test) và còn 3 Major. F2 (biên lai) đã sửa ở mã; F1 và F3 chưa sửa vì cần người quyết. Số khoá không bị đổi.

| Mã | Việc | Trạng thái |
|---|---|---|
| F1 | `init-env.mjs` còn ghi sẵn `ZALOPAY_KEY1/2`; `application.properties` và `docker-compose.yml` còn giá trị mặc định sau dấu `:`. Kế hoạch có nói bỏ; đổi sẽ làm các `.env` hiện có thiếu khoá không khởi động | Mở, chờ người quyết (`PLAN.md` mục 5) |
| F3, R1 | `createOrder` (gọi HTTP ra ZaloPay) vẫn nằm trong giao dịch DB của `createTopUp`. Q16 đã duyệt việc tách ra; mã chưa làm. Rủi ro: cổng chậm giữ kết nối DB, và có thể có đơn mồ côi ở cổng nếu commit lỗi. Hiện có giới hạn thời gian chờ của `zaloPayRestTemplate` | Mở, chờ người quyết (`PLAN.md` mục 5) |
| F2, R2, R3 | Biên lai nạp tiền | Đã sửa |
| F4, F6, F7, F9, F10 | Minor ở mã (cửa 2 giây, vé `ISSUED` quá hạn, `ModeId` cứng, 400 chưa ghi `tblSystemLog`, lỗi đọc số dư) | Mở |
| F11 | Sổ cái lọc trong bộ nhớ | Rủi ro đã biết, như ở trên |
| F12 | T22, S10, S12, S15 | Chưa đạt, chưa đổi kết quả trong `TEST.md` |

Giới hạn tốc độ hỏi cổng (2 giây mỗi đơn) nằm trong bộ nhớ một tiến trình, chỉ đúng khi chạy một máy chủ. Khi chạy nhiều bản cần chuyển sang `tblIdempotencyKey` hoặc khoá hàng. Phạm vi review có giới hạn: `RideHistoryList`, `WalletLedgerList`, `MyTicketsList`, `TicketsScreen`, `MyCardPanel`, `PublishedTimetable`, `RouteExplorer`, `PageHero`, `navConfig` chưa được đọc kỹ, không phải đã sạch.

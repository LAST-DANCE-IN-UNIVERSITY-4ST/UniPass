# PLAN: UNI-80 — Đại cải tạo giao diện hành khách (Thu) và rà soát backend ví, nạp tiền, lịch sử, tìm chuyến

Nguồn: `SPECS.md` (19 Answer, `approve 1` ngày 2026-11-11). Không có công thức giá hay phân bổ mới: giao diện chỉ hiển thị số nguyên đồng backend trả. Mọi con số kỳ vọng nằm trong `TEST.md`.

## 0. Giả định kỹ thuật (G) cần anh/chị xác nhận ở báo cáo bước 2

`SPECS.md` im lặng ở các điểm dưới. Tôi chọn mặc định an toàn nhất; sửa lại ở bước 3 nếu anh/chị muốn khác. Không điểm nào đổi tiền hay số khoá.

| # | Giả định | Vì sao |
|---|---|---|
| G1 | `from` > `to` ở sổ cái và lịch sử chuyến trả 400 `INVALID_KEY` (mã lỗi đã có, dùng lại) thay vì trả danh sách rỗng | Rỗng làm người dùng tưởng chưa có giao dịch |
| G2 | Chip sổ cái dùng tham số mới `category`: `TOPUP` = dòng TOPUP; `SPEND` = thẻ chuyến (hold + release gộp), hold chưa hoàn, trừ cước, mua vé, phụ thu; `REFUND` = release đứng riêng và REFUND. `ADJUSTMENT` và `REVERSAL` chỉ hiện ở "Tất cả". Lọc sau khi gộp thẻ nên thẻ chuyến không bị tách đôi. Giá trị lạ → 400 | Phân loại chỉ là cách hiển thị, không đổi số dư. `entryType` cũ giữ nguyên |
| G3 | Lịch sử chuyến: `mode` = `BUS` / `METRO`; `q` cắt khoảng trắng, 2–100 ký tự, so khớp không phân biệt hoa thường với mã tuyến, tên tuyến, tên điểm lên và tên điểm xuống; ký tự `%` và `_` là chữ thường, không phải ký tự đại diện | Tránh quét toàn bảng và lỗi thoát ký tự |
| G4 | `totalElements`, `totalPages` và trang trả về luôn tính theo cùng bộ lọc | Phân trang không lệch |
| G5 (đã có) | Callback ZaloPay hợp lệ (MAC đúng, `app_id` đúng, số tiền khớp) đến khi đơn là `FAILED` hoặc `CANCELLED` thì cộng ví đúng một lần, ghi cảnh báo `tblSystemLog` mức WARN, trả `return_code=1`; lặp lại trả `2` (Q16 = A) | Khách đã bị trừ tiền trên cổng |
| G6 | `GET /payments/zalopay/return` không có phiên chỉ trả `status`, `amountVnd`, `appTransId`, `sandbox`, `expiresAt`; không trả `paymentId`, `transitAccountId` | Thu hẹp dữ liệu khi không đăng nhập (Q16) |
| G7 | `/return` gọi ZaloPay tối đa một lần mỗi 2 giây cho cùng `app_trans_id`; gọi dày hơn trả trạng thái đã lưu, không hỏi cổng | Giới hạn tốc độ không cần thư viện mới (Q16). Bộ nhớ trong một tiến trình, ghi rõ giới hạn một máy chủ |
| G8 | Vé "Đang dùng" = trạng thái `ACTIVE` hoặc `ISSUED` mà `validTo` rỗng hoặc chưa qua; còn lại ("Đã hết hạn") = `EXPIRED`, `EXHAUSTED`, `CANCELLED` hoặc `validTo` đã qua. Đồng hồ trình duyệt chỉ để đếm ngược hiển thị | Q11 |
| G9 | Trang chủ hành khách nằm ở `/home`. Các đường dẫn cũ `/card`, `/history`, `/recommendations` chuyển hướng (`/history` → `/trips?tab=history`; `/recommendations` → `/trips?tab=suggest`; `/card` → `/home`). Sau đăng nhập hành khách vào `/home` | Q2, Q15 |
| G10 | Q10 đọc theo hướng "đổi cách trình bày luồng mua vé", không làm bộ tìm hành trình đa phương tiện (xem `SESSION.md`) | Không có nguồn cho giá chuyển tuyến |
| G11 | Fallback nạp trực tiếp khi cổng trả 503 giữ nguyên, nhưng biên lai ghi "Nạp trực tiếp (chế độ demo)" để không lẫn với giao dịch cổng | Q22 (UNI-79) |
| G12 | Không xoá file nào trong task này. `TicketHero.tsx`, `RecommendationCard.tsx` chỉ ngừng dùng; xin xác nhận xoá ở bước 4 | Quy tắc xoá file |

## 1. Backend (Spring Boot, `server/src/main/java/vn/unipass/`)

| File | Việc |
|---|---|
| `enums/LedgerCategory.java` (mới) | `TOPUP`, `SPEND`, `REFUND`. Hàm `of(LedgerEntryResponse)` nằm trong calculator, không trong enum |
| `service/calculator/LedgerCategoryRules.java` (mới) | Hàm thuần: thẻ nào thuộc nhóm nào (G2). Test không cần Spring |
| `controller/WalletController.java` | Thêm `category` (tuỳ chọn) cho `GET /wallets/{id}/ledger`; `@Operation`, `@ApiResponses` 400 |
| `service/WalletService.java`, `service/impl/WalletServiceImpl.java` | `getLedger(..., category, page, size)`: kiểm `from`≤`to` (G1), lọc sau `WalletStatementComposer.present` (G2), log vào `tblSystemLog` |
| `controller/RideController.java` | Thêm `from`, `to`, `mode`, `q` cho `GET /rides/mine`; annotation |
| `service/RideHistoryService.java`, `service/impl/RideHistoryServiceImpl.java` | Nhận `RideHistoryFilter` (record trong `dto/request/ride/`), kiểm G1/G3, truyền xuống repository |
| `dto/request/ride/RideHistoryFilter.java` (mới) | Record `from`, `to`, `mode`, `q` đã chuẩn hoá |
| `repository/RideJdbcRepository.java` | `countByAccount` và `findByAccount` nhận bộ lọc: `BoardedAt` khoảng, `ModeId`, so khớp `q` bằng `ILIKE` với `escape`, join `tblRoute` và `tblStop` (không đổi schema) |
| `service/impl/TopUpPaymentServiceImpl.java` | **Đã có sẵn (commit `f923980`, UNI-79):** G5 cộng ví khi callback đến sau khi đơn `FAILED`, kiểm `app_id`, gửi `expire_duration_seconds`, chốt chặn host sandbox (`ZaloPayEndpoints`, `allowProduction`, `ZALOPAY_ALLOW_PRODUCTION` trong `application.properties`, `init-env.mjs`, `docker-compose.yml`), ca `t22`–`t24` và `ZaloPayEndpointsTest`. **Còn làm:** tách lời gọi `createOrder` ra ngoài giao dịch DB (ghi PENDING và commit trước, gọi cổng, rồi cập nhật), G6, G7 |
| `dto/response/wallet/TopUpReturnResponse.java` (mới), `mapper/TopUpPaymentMapper.java` | DTO gọn cho `/return` (G6), qua MapStruct |
| `controller/ZaloPayCallbackController.java`, `service/TopUpPaymentService.java` | `/return` trả `TopUpReturnResponse`; annotation cập nhật |
| `scripts/init-env.mjs`, `.env.example` | Để trống `ZALOPAY_KEY1`, `ZALOPAY_KEY2` (quy tắc không dán khoá vào cấu hình) và ghi cách lấy từ FAQ ZaloPay; `application.properties`: bỏ giá trị mặc định sau dấu `:` của các khoá ZaloPay. `.env.example` tôi không sửa được do quyền; dán tay khối sẽ đưa ở bước 4 |

Không đổi bảng, cột hay migration. Không thêm thư viện. Sổ cái vẫn tải toàn bộ dòng của tài khoản rồi cắt trang trong bộ nhớ (hành vi hiện có); ghi rủi ro hiệu năng vào `docs/` bước 4, không sửa trong task này.

## 2. Frontend (`frontend/src/`)

| File | Việc |
|---|---|
| `components/layout/navConfig.ts` | Mục hành khách còn: Trang chủ (`/home`, `HomeOutlined`), Vé (`/tickets`, `ScheduleOutlined`), Ví (`/wallet`, `WalletOutlined`), Chuyến đi (`/trips`, `CompassOutlined`), Hồ sơ (`/profile`). Mỗi chức năng một icon riêng (Q14) |
| `components/layout/BottomNav.tsx` | Đã có thanh dưới cho hành khách; chỉ rà lại sau khi còn 5 mục (nhãn không cắt, vùng chạm ≥ 48 px) |
| `components/layout/PageHero.tsx` | Thêm biến thể `compact` (tiêu đề + phụ đề, không ảnh cảnh quan); trang staff giữ nguyên (Q4) |
| `features/auth/lib/destination.ts` | Hành khách sau đăng nhập vào `/home` (G9) |
| `app/(dashboard)/home/page.tsx` (mới), `features/home/components/PassengerHome.tsx` (mới) | Trang chủ: thẻ chào, nút Nạp / Mua vé / Chuyến đi, vé đang dùng (đếm ngược), mã QR thẻ; số dư hiện khi chưa có vé đang dùng (Q5) |
| `features/card/components/MyCardPanel.tsx` | Dùng lại phần mã QR; bỏ `PageHero`; số dư chỉ hiện khi không có vé đang dùng (Q5) |
| `app/(dashboard)/card/page.tsx`, `history/page.tsx`, `recommendations/page.tsx` | Thành trang chuyển hướng (G9) |
| `app/(dashboard)/profile/page.tsx` | Đổi hai liên kết `/card`, `/history` sang `/home`, `/trips?tab=history` |
| `app/(dashboard)/trips/page.tsx` (mới), `features/trips/components/TripsScreen.tsx` (mới) | Ba tab: Tìm chuyến, Lịch sử, Gợi ý; đọc `?tab=` |
| `features/trips/components/TripSearch.tsx` (mới) | Một ô tìm + bộ lọc bus/metro, chuyển Danh sách / Bản đồ; dùng lại `PublishedTimetable` và `RouteExplorer` (Q9) |
| `features/timetable/components/PublishedTimetable.tsx`, `features/tickets/components/RouteExplorer.tsx` | Nhận ô tìm và loại xe từ ngoài, bỏ ô lọc riêng và banner |
| `features/trips/components/TripSuggestionNotice.tsx` (mới) | Thẻ "Gợi ý chuyến đi", ghi "Tính năng đang phát triển" (Q3); không gọi API gợi ý vé |
| `features/ride/components/RideHistoryList.tsx`, `features/ride/components/RideHistoryFilters.tsx` (mới), `features/ride/lib/rideFilter.ts` (mới), `types/ride.ts`, `services/rideService.ts` | Lọc ngày, loại xe, ô tìm; gửi `from/to/mode/q` (Q8) |
| `app/(dashboard)/tickets/page.tsx`, `features/tickets/components/TicketsScreen.tsx` | Hai tab: Mua vé, Vé của tôi; bỏ `TicketHero`, bỏ hai tab tra cứu (đã sang `/trips`) |
| `features/tickets/components/BuyTicketFlow.tsx`, `ProductPicker.tsx`, `OrderSummary.tsx` | Trình bày thành ba bước: chọn vé → xác nhận (loại vé, phạm vi, hiệu lực, giá, tổng) → thanh toán từ ví; chỉ dữ liệu backend đã có (G10) |
| `features/tickets/components/MyTicketsList.tsx`, `TicketDetailModal.tsx`, `features/tickets/lib/ticketGrouping.ts` (mới) | Nhóm "Đang dùng" và "Đã hết hạn"; đếm ngược (Q11, G8) |
| `features/wallet/components/WalletPanel.tsx` | Tiêu đề gọn, thẻ số dư, hai tab Nạp tiền / Giao dịch; bỏ phụ đề kiểu lập trình viên |
| `features/wallet/components/WalletTopUpForm.tsx`, `QuickAmountChips.tsx` (mới) | Mệnh giá nhanh 50.000 / 100.000 / 200.000 / 500.000 đ; thông báo SANDBOX một câu, lấy từ backend (Q6, Q18); fallback giữ (G11) |
| `features/wallet/components/TopUpResultPanel.tsx`, `TopUpReceipt.tsx` | Dùng `/return` gọn (G6); nút "Kiểm tra lại" khi hết lượt chờ; hiện số tiền, mã giao dịch, hạn thanh toán; hướng dẫn quét QR chuyển về đây; nút tải biên lai PDF (Q13) |
| `features/wallet/lib/topUpReceiptPdf.ts` (mới) | Tạo PDF biên lai nạp thành công bằng `pdfmake` (đã duyệt UNI-78 Q17, theo cách `features/clearing/lib/pdfReport.ts` đã làm) |
| `features/wallet/components/WalletLedgerList.tsx`, `LedgerCategoryChips.tsx` (mới), `lib/ledgerLabel.ts` | Chip Tất cả / Nạp / Chi tiêu / Hoàn + chọn ngày (Q7); gửi `category` |
| `types/wallet.ts`, `services/walletService.ts` | `category`, `TopUpReturnDto`, bỏ `transitAccountId` khỏi kết quả `/return` |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Khoá mới, bỏ khoá không còn dùng của trang đã gộp (không xoá khoá đang dùng) |
| `public/zalopay.js` | Đặt `ZaloPay.isDebug = false` (một dòng); không đổi gì khác |

## 3. Kiểm thử và tài liệu

Backend (`server/src/test/java/vn/unipass/`): `wallet/WalletLedgerFilterScenarioTest` (mới), `ride/RideHistoryFilterScenarioTest` (mới), mở rộng `wallet/ZaloPayTopUpScenarioTest`, `wallet/FakeZaloPayGatewayClient`, `service/LedgerCategoryRulesTest` (mới, JUnit thuần), `mapper/TopUpPaymentMapperTest`, `config/ZaloPayPropertiesGuardTest` (mới, JUnit thuần).

Frontend (`frontend/tests/`): `unit/tickets/ticketGrouping.test.ts`, `unit/ride/rideFilter.test.ts`, `unit/layout/navConfig.test.ts` (cập nhật), `components/wallet/WalletTopUpForm.test.tsx`, `TopUpResultPanel.test.tsx`, `WalletLedgerList.test.tsx` (mới), `components/tickets/*`, `unit/wallet/topUpReceiptPdf.test.ts`; `frontend/e2e/wallet-topup-flow.spec.ts` và `e2e/trips-filters.spec.ts` (Playwright, bước 4, API được chặn bằng `page.route`, không gọi ZaloPay thật).

Tài liệu bước 4 (không viết ở bước 3): `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-80-giao-dien-hanh-khach.md` và `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-80-giao-dien-hanh-khach.md`, `docs/overview/.../bao/uni-80-loc-lich-su-chuyen-di.md`, bảng icon (Q14), cập nhật `docs/report/00-phan-cong.md` (đụng file của Bảo), `docs/deploy/zalopay-sandbox.md` (khoá, cảnh báo định danh). `docs/api/` tạo bằng `bash scripts/unipass.sh docs`. `DELIVERY.md` ở bước 5.

## 4. Thứ tự làm

1. Backend ZaloPay (G5–G7, chốt chặn host) và ca kiểm thử. 2. Backend lọc sổ cái và lịch sử chuyến. 3. Vỏ ứng dụng: `navConfig`, `PageHero`, trang chuyển hướng. 4. Trang chủ, Trang vé, Trang chuyến đi. 5. Ví (nạp, kết quả, giao dịch). 6. Cổng 3a: chỉ `npx tsc --noEmit`, gửi bảng màn, chờ `approve ui`.

## 5. Thay đổi so với kế hoạch (ghi lúc làm bước 3)

| Việc | Lý do |
|---|---|
| Thêm `enums/TopUpChannel.java` và trường `topUpChannel` vào `WalletBalanceResponse` (qua `WalletMapper`, đặt ở `WalletServiceImpl.getBalance`) | Màn nạp tiền cần biết kênh nạp **trước khi** nhập số tiền để hiện đúng nhãn (Q18). Thay luôn cho cách "thử cổng, lỗi 503 thì nạp trực tiếp" của G11: kênh `DIRECT_DEMO` đi thẳng đường nạp trực tiếp, kênh `NONE` không hiện form |
| Không tách lời gọi `createOrder` ra khỏi giao dịch DB (mục 1) | Giao dịch của `IdempotencyService.execute` phải gồm cả việc tạo đơn; nếu cổng từ chối thì ném lỗi và bản ghi `PENDING` được huỷ cùng giao dịch, không để đơn kẹt. Lời gọi có giới hạn thời gian chờ (`zaloPayRestTemplate`). Ca T22 (cổng từ chối không để lại đơn `PENDING`) chưa có ca chạy vì cổng giả luôn chấp nhận; bỏ phần "gọi ngoài giao dịch" của T23 |
| `ticketGroupOf` coi `ISSUED` (đã mua, chưa quẹt) là "Đang dùng"; `REFUNDED` là "Đã hết hạn" | Trạng thái `ISSUED` và `REFUNDED` có trong `types/ticket.ts`; G8 chưa nêu |
| Trang vé mặc định mở tab "Vé của tôi"; `?tab=buy` mở Mua vé. Trang ví mặc định mở "Giao dịch"; `?tab=topup` mở Nạp tiền | Trang chủ có nút trỏ thẳng tới đúng tab |
| `RideHistoryFilter` đặt ở `domain/ride/` (không phải `dto/request/ride/`) | `repository` không được phụ thuộc `dto` |
| `PageBreadcrumb` đã có sẵn (chỉ hàng "Trang chủ > tên trang"); `PageHero compact` dùng lại nó | Không thêm thành phần mới |
| Thêm `paidAt` vào `TopUpReturnResponse`; biên lai trang kết quả ghi giờ thanh toán thật và nhãn "Số dư hiện tại"; bỏ dòng "Phí giao dịch: Miễn phí" ở biên lai và PDF | `REVIEW.md` F2, R2, R3: số dư và giờ lấy từ lúc đọc, dòng phí không có nguồn |
| Chưa làm: để trống `ZALOPAY_KEY1`, `ZALOPAY_KEY2` trong `init-env.mjs` và bỏ giá trị sau dấu `:` trong `application.properties`, `docker-compose.yml` (mục 1 của kế hoạch) | Đổi sẽ làm các `.env` hiện có thiếu khoá không khởi động được; không đọc được `.env` để kiểm. Chờ người dùng quyết (REVIEW.md F1) |
| Chưa làm: tách `createOrder` khỏi giao dịch DB | Xem dòng trên của mục này; chờ người dùng quyết (REVIEW.md R1, F3) |

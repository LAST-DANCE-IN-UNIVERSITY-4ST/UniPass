Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: `.vibe/UNI-38/SPECS.md` §6, `PLAN.md`, `TEST.md`

# Chương 3 — Cài đặt và thử nghiệm ba màn hình hành khách

## 3.1. Kiến trúc

### 3.1.1. Website

Next.js App Router (route group `(dashboard)`), Client Component cho cả ba màn hình (đều có tương tác: chọn gói, bấm tạo thẻ, polling QR 30 giây) — không có Server Component bất đồng bộ nào cần Playwright.

### 3.1.2. Backend

Spring Boot 3.4. Hai service đọc mới: `PassengerAccountService` (get-or-create `tblTransitAccount`), thêm hàm đọc vào `TicketRecommendationService` đã có.

### 3.1.3. PostgreSQL

Không migration. Dùng lại `tblTransitAccount` (V07), `tblTicketRecommendation` (V12).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo

`PassengerAccountService`/`Impl`, `TransitAccountResponse`, `TransitAccountMapper`, `TransitAccountController`. Thêm `findActiveForMyAccount()` vào `TicketRecommendationService`/`Impl`, `TicketRecommendationResponse`, `TicketRecommendationMapper`, `TicketRecommendationController`, một hàm tìm mới ở `TicketRecommendationRepository`.

### 3.2.2. Các API

Hai endpoint hành khách đã đăng nhập: `GET /api/v1/transit-accounts/mine`, `GET /api/v1/ticket-recommendations/mine`. Tài liệu: [docs/api/thu.md](../../../api/thu.md), sinh lại bằng `scripts/unipass.sh docs` (`check=ok`).

### 3.2.3. Cơ sở dữ liệu và kết nối

`findMine()` ghi trong một giao dịch, bắt lỗi vi phạm chỉ mục duy nhất khi hai lời gọi đụng nhau, đọc lại dòng đã thắng — không ném lỗi lên hành khách.

## 3.3. Cài đặt phía client

### 3.3.1. Khởi tạo

Bốn service gọi API mới (`transitAccountService`, `fareMediumService`, `ticketOrderService`, `ticketRecommendationService`), hai kiểu dữ liệu mới (`wallet.ts`, `ticket.ts`). Thêm `qrcode.react@4.2.0`.

### 3.3.2. Xây dựng giao diện

`/tickets` (T16a, `BuyTicketFlow` + `ProductPicker` + `OrderSummary`), `/card` (T16b, `MyCardView` + `QrDisplay` + `ActivateCardButton`), `/recommendations` (T16c, `RecommendationCard`, route mới thêm vào thanh điều hướng dưới của hành khách).

### 3.3.3. Kết nối API

`apiClient.ts` thêm tuỳ chọn `headers` (phát hiện lúc viết code: chưa có chỗ gửi `Idempotency-Key`). `ticketOrderService` nhận `idempotencyKey` làm tham số, không tự sinh (sửa theo `auto-review` vòng 1, R1): `ProductPicker` sinh một key ổn định theo gói đang chọn (`useMemo` theo `selected`, đổi gói mới đổi key), `BuyTicketFlow` sinh một key trả tiền ổn định theo đơn (`useMemo` theo `order`) — thử lại đúng hành động (mạng chậm, bấm lại) dùng lại đúng key, kích hoạt đúng cơ chế chống lặp `tblIdempotencyKey` phía server mà trước đó không bao giờ được dùng tới.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, Node 24, PostgreSQL 16 (Docker). Lệnh: `scripts/unipass.sh test` (Spring Boot), `cd frontend && npm test` (Vitest + RTL).

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| `transit-accounts/mine` get-or-create | T1-T3 | Chưa có account → tạo mới; gọi lại không tạo thêm; account có sẵn trả đúng | Đạt |
| `ticket-recommendations/mine` | T4-T6, T16 | Có gợi ý còn hạn → đúng trường; không có hoặc đã hết hạn → rỗng; hành khách mới gọi `/recommendations` trước, tự mở account không lỗi giao dịch chỉ-đọc (sửa theo review Đ2) | Đạt |
| T16a mua vé, xem giá, trả tiền | T7-T10 | Chọn đúng gói; giá hiện đúng từ server; trả tiền hiện mã vé; số dư không đủ hiện liên kết `/wallet` | Đạt |
| T16b thẻ & QR | T11-T13 | Chưa có thẻ → nút tạo đúng account; có thẻ → vẽ đúng chuỗi QR; quá 30 giây tự gọi lại | Đạt |
| T16c gợi ý | T14-T15 | Có gợi ý → đúng số tiền và tên gói; không có → trạng thái rỗng | Đạt |

Chạy riêng: `TransitAccountScenarioTest` 3/3, `TicketRecommendationScenarioTest` 12/12 (8 cũ UNI-37 + 3 T4-T6 + 1 T16 sửa theo review). Cả bộ Spring Boot: **594/594 Đạt** (587 trước UNI-38 + 7 ca mới). Frontend cả bộ Vitest: **218/218 Đạt** (208 trước UNI-38 + 10 ca mới, gồm T17 sửa theo round 2; `navConfig.test.ts` U2 cập nhật số mục nav 5→6, không phải lỗi logic). `npm run build` thành công, có đúng route `/recommendations`.

### Sửa theo `auto-review` vòng 1

`REVIEW.md` ban đầu `KHÔNG KHỚP`: 2 Major (Đ1 `PassengerAccountServiceImpl.openAccount` dùng `save()` thay vì `saveAndFlush()` nên race hai lần gọi đồng thời không chắc bị bắt đúng lúc; Đ2 `findActiveForMyAccount()` mang `@Transactional(readOnly=true)` nhưng có thể lồng nhánh ghi mở account lần đầu của `findMine()` — Postgres từ chối ghi trong giao dịch chỉ-đọc), 1 Minor (Đ3 chuỗi lỗi `TICKET_ORDER_NOT_PAYABLE` chép sai so với `ErrorCode.java`), và một câu hỏi CRITICAL (R1: `Idempotency-Key` sinh mới mỗi lần gọi thay vì giữ nguyên khi thử lại, nên cơ chế chống trùng ở server không bao giờ được dùng tới). Người dùng trả lời R1: giữ cùng key khi thử lại cùng hành động. Đã sửa cả bốn, thêm ca T16 chứng minh Đ2. Chạy lại: `TicketRecommendationScenarioTest` 12/12, cả bộ Spring Boot 594/594, frontend 217/217.

### Sửa theo `auto-review-round2`

`REVIEW-2.md` cho điểm **3/3**, hai ghi chú Minor không chặn `approve 4` đã sửa cả hai: N1 (không có test Vitest nào xác minh thật việc giữ nguyên `Idempotency-Key` khi thử lại — thêm T17: lỗi mạng lần đầu, thử lại, hai lần gọi `POST /ticket-orders` có đúng cùng header); N2 (chương 2 overview còn chữ "save" thay vì "saveAndFlush" theo Đ1 — đã sửa chữ). Chạy lại: `BuyTicketFlow.test.tsx` 5/5, cả bộ Vitest 218/218.

**Đối chiếu spec** (chép từ `SPECS.md` §6). Kết luận: `KHỚP SPEC`.

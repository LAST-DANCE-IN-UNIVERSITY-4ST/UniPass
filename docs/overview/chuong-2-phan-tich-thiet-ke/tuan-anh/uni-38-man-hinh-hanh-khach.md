Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: `.vibe/UNI-38/SPECS.md`, `PLAN.md`

# Chương 2 — Phân tích và thiết kế ba màn hình hành khách

## 2.1. Yêu cầu chức năng

- T16a `/tickets`: chọn 1 trong 3 gói → `POST /ticket-orders` (giá server chốt) → `POST /ticket-orders/{id}/payments` (trả bằng ví) → hiện mã vé đã phát hành.
- T16b `/card`: chưa có thẻ → nút tạo thẻ ảo (`POST /fare-media/app-qr`); có thẻ `APP_QR` → vẽ QR (`GET /fare-media/{id}/qr`), tự lấy lại mỗi 30 giây.
- T16c `/recommendations` (route mới, thêm vào thanh điều hướng dưới): `GET /ticket-recommendations/mine`, chỉ xem.

## 2.2. Yêu cầu nghiệp vụ

- Không màn hình nào tính giá, tiết kiệm hay trạng thái thẻ — chỉ hiển thị đúng số/chữ API trả (`.cursor/rules/unipass-nextjs.mdc`).
- Phát hiện lúc phân tích (Q1, Q6): không có endpoint nào trả `transitAccountId` của người đăng nhập, và không có mã nào từng tạo `tblTransitAccount` cho hành khách mới — `GET /transit-accounts/mine` giải quyết cả hai bằng "get-or-create".
- Phát hiện (Q2): không có endpoint đọc gợi ý — thêm `GET /ticket-recommendations/mine`, chỉ đọc, không đổi hành vi ghi của UNI-37.
- Mua vé chỉ một gói mỗi lần (Q4) — API cho phép nhiều dòng nhưng không nguồn nào yêu cầu mua nhiều cùng lúc ở đây.

## 2.3. Phân tích

### 2.3.1. Tĩnh

Hai service Spring Boot mới: `PassengerAccountService` (get-or-create), và một hàm đọc thêm vào `TicketRecommendationService` đã có (UNI-37). Phía client: bốn service gọi API (`transitAccountService`, `fareMediumService`, `ticketOrderService`, `ticketRecommendationService`), mỗi hàm tự narrow kiểu dữ liệu trả về, đúng mẫu `authService.ts` đã có.

### 2.3.2. Động

```text
BuyTicketFlow        → transitAccountService.fetchMyTransitAccount (lần đầu)
                      → ticketOrderService.placeTicketOrder (chọn gói → giá server)
                      → ticketOrderService.payTicketOrder (trả ví → vé phát hành)
MyCardView            → transitAccountService → fareMediumService.fetchMyFareMedia
                      → fareMediumService.activateAppQr (nếu chưa có thẻ)
                      → fareMediumService.fetchCurrentQr (lặp lại mỗi 30 giây)
RecommendationCard    → ticketRecommendationService.fetchMyActiveRecommendation (chỉ đọc)
```

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

`PassengerAccountServiceImpl.findMine()`: đọc `tblTransitAccount` theo `PassengerId`; không có thì `saveAndFlush` một dòng mới (`STORED_VALUE`, `ACTIVE` — `saveAndFlush`, không phải `save`, để câu `INSERT` chạy ngay, đúng lúc bắt được race, sửa theo `auto-review` Đ1), bắt `DataIntegrityViolationException` khi đụng `UX_tblTransitAccount_Open` do gọi đồng thời, đọc lại dòng đã thắng. `TicketRecommendationServiceImpl.findActiveForMyAccount()`: gọi `PassengerAccountService` lấy `transitAccountId`, đọc đúng dòng `ACTIVE` chưa quá `ValidUntil`.

### 2.4.2. Lược đồ CSDL

Không bảng, không cột nào mới. Không FK mới. `GET /transit-accounts/mine` chỉ dùng cột đã có từ V05/V07; `GET /ticket-recommendations/mine` chỉ đọc `tblTicketRecommendation` đã có từ UNI-37.

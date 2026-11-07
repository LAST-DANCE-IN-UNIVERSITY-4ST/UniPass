# DELIVERY: UNI-75

## Tóm tắt

Task UNI-75 nâng cấp module Thu theo mẫu `assets/`, thêm hủy vé có hoàn tiền, màn lập lịch phân bổ cho Kiên, PIN ví kiểu MoMo, và lịch sử chuyến đi API thật. Phần lớn mã sản xuất (entity/repo/mapper/service/controller `WalletPin*`, `RideHistory*`, `RideController`, migration `V27`, 6 màn hình frontend) đã nằm trong commit `b5ac07e` ("UNI-72: enhance wallet system") do người dùng tự commit trước phiên này. Phần commit này chỉ gồm những gì hoàn thiện/sửa trong phiên làm việc hôm nay (06/11/2026): vá 1 lỗi schema có sẵn phát hiện lúc code (Q13), vá 1 Major phát hiện ở review vòng 1, viết nốt test T16-T19/U1/U2, toàn bộ tài liệu tổng kết, và 1 lỗi giao diện trùng tiêu đề được người dùng báo trực tiếp.

### Việc đã làm trong phiên này

1. **Sửa lỗi schema có sẵn (SPECS Q13)**: `tblPayment.Direction` là `char(2)` từ V08 nhưng ràng buộc đã khai từ đầu cho phép `'OUT'` (3 ký tự) — không bao giờ ghi được cho tới tính năng hủy vé này. Hỏi người dùng, chọn mở rộng cột. Thử `char(3)` trước, phát hiện PostgreSQL đệm khoảng trắng làm vỡ `PaymentDirection.valueOf()` khi đọc qua JPA — sửa đúng thành `varchar(3)` (migration `V28`), đồng thời sửa `@JdbcTypeCode` trên entity `Payment.java` khớp theo.
2. **Review vòng 1 phát hiện 1 Major (R1)**: `TopUpRequest.pin` và `SetWalletPinRequest.newPin` chỉ có `@Pattern`, không có `@NotBlank` — thiếu hẳn trường này làm `BCryptPasswordEncoder` ném `IllegalArgumentException` không bắt được → HTTP 500 thay vì 400 đúng nghiệp vụ "bắt buộc PIN". Đã vá, thêm 2 ca hồi quy T18/T19.
3. **Review vòng 2 phát hiện 1 Major tài liệu (N1)**: `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2 chưa cập nhật theo quyết định mới của UNI-75 Q1 (hoàn tiền tự động, không duyệt 2 người) — mâu thuẫn tài liệu nguồn với hành vi mã thật. Đã vá: sửa §5.2 và thêm dòng quyết định vào `docs/database/06-ticket-sales.md` §7.
4. **Viết nốt T16, T17 (lịch sử chuyến đi), U1, U2 (mapper)**: `RideHistoryScenarioTest.java`, `WalletPinMapperTest.java`, `RideHistoryMapperTest.java` — tất cả chạy thật trên PostgreSQL, không snapshot.
5. **Sửa lỗi giao diện trùng tiêu đề (người dùng báo trực tiếp)**: `TicketsScreen.tsx` và `WalletPanel.tsx` cùng hiện cả `PageHero` lẫn `HeroBanner` xếp chồng (2 khối tiêu đề cho cùng 1 trang). Tách phần breadcrumb của `PageHero` ra `PageBreadcrumb.tsx` dùng chung, đổi 2 màn này sang `PageBreadcrumb` + `HeroBanner`.
6. **Viết tài liệu tổng kết**: `docs/overview/` chương 2 và chương 3 cho UNI-75, cập nhật `docs/report/00-phan-cong.md`.

### Việc đã làm trong một phiên trước (đã nằm trong `b5ac07e`, không phải commit này)

Hủy vé có hoàn tiền (`TicketOrderService.cancelTicket`), PIN ví MoMo (bảng `tblWalletPin`, `WalletPinService`), lịch sử chuyến đi (`GET /rides/mine`), và nâng cấp giao diện 6 màn Thu theo mẫu `assets/`. Chi tiết: `.vibe/UNI-75/SESSION.md` các dòng ngày 05/11/2026.

### Việc ngoài phạm vi commit này (đã merge riêng, không thuộc UNI-75)

Trong lúc chờ duyệt, người dùng yêu cầu pull `develop` về nhánh này — đã merge xong (commit `44c9af4`), mang theo UNI-69 (clearing/settlement thật của Kiên) và UNI-73. Màn `/settlement` của UNI-75 (`SettlementJobsPanel.tsx`, chỉ là UI tạm theo SPECS Q5/Q6 "làm hộ vì chưa có UI") đã được thay bằng `SettlementScreen.tsx` thật của Kiên — 3 file `features/settlement/components/SettlementJobsPanel.tsx`, `services/settlementService.ts`, `types/settlement.ts` đã bị xóa trong commit merge đó (không nằm trong commit UNI-75 này).

## File đã stage cho commit này

```
A  .vibe/UNI-75/REVIEW-2.md
A  .vibe/UNI-75/REVIEW.md
M  .vibe/UNI-75/SESSION.md
M  .vibe/UNI-75/SPECS.md
M  .vibe/UNI-75/TEST.md
M  docs/api/do.md
M  docs/api/openapi.json
M  docs/api/thu.md
M  docs/database/06-ticket-sales.md
A  docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md
A  docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md
M  docs/report/00-phan-cong.md
M  docs/specs/tuan-anh/srs-06-ban-ve.md
A  frontend/src/components/layout/PageBreadcrumb.tsx
M  frontend/src/components/layout/PageHero.tsx
M  frontend/src/features/tickets/components/TicketsScreen.tsx
M  frontend/src/features/wallet/components/WalletPanel.tsx
M  server/src/main/java/vn/unipass/dto/request/wallet/SetWalletPinRequest.java
M  server/src/main/java/vn/unipass/dto/request/wallet/TopUpRequest.java
M  server/src/main/java/vn/unipass/entity/Payment.java
M  server/src/main/java/vn/unipass/service/impl/WalletPinServiceImpl.java
M  server/src/main/resources/db/migration/V28__payment_direction_width.sql
A  server/src/test/java/vn/unipass/mapper/RideHistoryMapperTest.java
A  server/src/test/java/vn/unipass/mapper/WalletPinMapperTest.java
A  server/src/test/java/vn/unipass/wallet/RideHistoryScenarioTest.java
A  server/src/test/java/vn/unipass/wallet/WalletPinScenarioTest.java
```

## Commit message đề xuất

```
UNI-75: fix PIN validation gap, Direction column type, duplicate screen headers; finish ride-history tests and docs
```

## Chạy và triển khai

- Backend: `bash scripts/unipass.sh` (host) hoặc `bash scripts/unipass.sh start` (Docker đầy đủ). Migration `V28` đã có từ trước; nếu máy nào đã chạy `V28` với nội dung `char(3)` cũ trước khi vá, cần: `UPDATE flyway_schema_history SET checksum = 825187344 WHERE version = '28';` rồi `alter table tblPayment alter column Direction type varchar(3);` thủ công một lần (đã làm trên máy này, ghi lại để máy khác không bị vướng lại).
- Frontend: `npm run dev` trong `frontend/`.
- Không có migration mới trong commit này (V28 đã có từ trước, chỉ sửa nội dung file trước khi ai khác pull — ai đã pull `V28` bản `char(3)` cũ cần chạy lại 2 lệnh ở trên).

## Biến môi trường

Không thêm biến môi trường mới trong commit này.

## Kết quả test (bước 4)

- Backend: `TicketCancelScenarioTest` (6), `WalletPinScenarioTest` (8, gồm T18/T19 mới), `RideHistoryScenarioTest` (2, T16/T17), `WalletTopUpScenarioTest` (25) — chạy chung 1 lượt: **41/41 PASS**. Sau khi merge develop, chạy lại cùng bộ + `SettlementRunScenarioTest` (38): **79/79 PASS**.
- Unit test: `WalletPinMapperTest`, `RideHistoryMapperTest` — **4/4 PASS**.
- Frontend: `npx tsc --noEmit` sạch, `npm run build` sạch (24 route), `npx vitest run` **262/265 PASS** (3 lỗi còn lại ở `Footer.test.tsx`, xác nhận có sẵn từ trước, không liên quan task này), `check-i18n.mjs` OK (746 khóa × 2).
- Đối chiếu spec (`SPECS.md` §6): **KHỚP SPEC** (sau khi vá R1, R2 ở review vòng 1 và N1 ở review vòng 2).
- Chi tiết từng ca T/U/S: `.vibe/UNI-75/TEST.md`.

## Thay đổi thiết kế cần báo team

| Bảng.cột | Thay đổi | Ghi ở đâu |
|---|---|---|
| `tblPayment.Direction` | `char(2)` → `varchar(3)` (migration `V28`, sửa đúng kiểu SQL sau khi phát hiện `char` đệm khoảng trắng) | `docs/database/06-ticket-sales.md` §7 "Nhật ký thay đổi thiết kế"; `.vibe/UNI-75/SPECS.md` Q13 |
| Quyết định nghiệp vụ: hoàn tiền hủy vé | Đảo quyết định cũ "hoàn tiền cần duyệt 2 người, chưa có MFA" (ngoài phạm vi) thành "hoàn 100% tự động, không duyệt" — không đổi bảng/cột | `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2; `docs/database/06-ticket-sales.md` §7; `.vibe/UNI-75/SPECS.md` Q1 |
| `tblWalletPin` (bảng mới) | Thêm bảng mới hoàn toàn cho PIN ví (không đổi bảng có sẵn) | `.vibe/UNI-75/SPECS.md` Q8 (đã làm ở phiên trước, không thuộc commit này) |

Người sở hữu bảng cần báo: Tuấn Anh (chủ module Thu, cũng là người quyết định ở đây — không cần báo chéo module khác vì không đụng bảng của Bảo/Kiên).

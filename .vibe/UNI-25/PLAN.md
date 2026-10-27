# Plan: UNI-25 — Tra giá vé thời gian theo đối tượng

Status: `APPROVED` (auto-advance từ approve 1, 27/10/2026)
Spec: `.vibe/UNI-25/SPECS.md` (APPROVED 27/10/2026)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Một quy tắc, một backend. Không migration, không thư viện mới, không endpoint.

## 1. Files

| # | File | Làm gì | Spec |
|---|---|---|---|
| F1 | `server/src/main/java/vn/unipass/enums/RiderClass.java` (mới) | `STANDARD`, `PRIORITY` (đúng CHECK của `V06`) | 1.1, Q8 |
| F2 | `server/src/main/java/vn/unipass/entity/TicketProduct.java` (mới) | Entity chỉ đọc cho `tblTicketProduct`: `ticketProductId`, `productCode`, `allowsPriorityPrice`, `isActive` cùng cột audit của `BaseEntity` | 1.3, 1.4, §3 |
| F3 | `server/src/main/java/vn/unipass/entity/TicketPrice.java` (mới) | Entity chỉ đọc cho `tblTicketPrice`: `ticketPriceId`, `ticketProductId`, `riderClass`, `priceVnd` (`Long`). Không ánh xạ `ValidDuring` (daterange), lọc ngày bằng SQL như `FareRule` ở UNI-24 | 1.2, §3 |
| F4 | `server/src/main/java/vn/unipass/repository/TicketProductRepository.java` (mới) | `findByProductCode` | 1.9, Q6, Q7 |
| F5 | `server/src/main/java/vn/unipass/repository/TicketPriceRepository.java` (mới) | Truy vấn native: dòng giá theo `(TicketProductId, RiderClass, ngày)` với `ValidDuring @> :onDate` | 1.2 |
| F6 | `server/src/main/java/vn/unipass/service/EntitlementService.java` (mới) | Giao diện của Bảo: `boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate)` kèm Javadoc hợp đồng Q3 | 1.8, Q3, Q8 |
| F7 | `server/src/main/java/vn/unipass/service/impl/DenyAllEntitlementService.java` (mới) | Bản mặc định của production: trả `false` cho mọi khách, nên chưa ai nhận giá ưu tiên cho đến khi Bảo nối bản thật | 1.8, Q4 (a) |
| F8 | `server/src/main/java/vn/unipass/service/calculator/RiderClassSelector.java` (mới) | Hàm thuần chọn hạng giá từ (hạng yêu cầu hoặc trống, sản phẩm cho phép ưu tiên, khách được xác nhận). Ném `PRIORITY_PRICE_NOT_ALLOWED` khi yêu cầu `PRIORITY` mà không đủ điều kiện | 1.4, Q1 (c) |
| F9 | `server/src/main/java/vn/unipass/service/TicketPriceService.java` (mới) | `TicketPriceQuote getTimePassPrice(String productCode, UUID passengerId, RiderClass requestedClass, LocalDate onDate)` | 1.1, Q1, Q8 |
| F10 | `server/src/main/java/vn/unipass/service/impl/TicketPriceServiceImpl.java` (mới) | Tra sản phẩm, hỏi `Entitlement` đúng lúc cần, chọn hạng, tra giá, dựng kết quả. Ngày trống thì hôm nay giờ Việt Nam (`Clock`). Ghi nhật ký `tblSystemLog` | 1.1 đến 1.9, Q2, Q7 |
| F11 | `server/src/main/java/vn/unipass/dto/response/ticket/TicketPriceQuote.java` (mới) | `ticketPriceId`, `productCode`, `riderClass` thực áp, `priceVnd` (`Long`), `onDate` | 1.7, Q5 |
| F12 | `server/src/main/java/vn/unipass/exception/ErrorCode.java` (sửa) | Thêm `TICKET_PRODUCT_NOT_FOUND` (404), `TICKET_PRICE_NOT_FOUND` (404), `PRIORITY_PRICE_NOT_ALLOWED` (422), thông báo tiếng Việt | 1.9, Q6 |
| F13 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-25-gia-ve-thoi-gian.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |

Không đụng: migration, dữ liệu seed, `FareService` và mọi file của UNI-24, `tblPassengerEntitlement` và mọi thứ của Bảo, bán vé (đơn, dòng đơn, phát hành vé).

Ghi chú F7 và cách nối: để luôn xác định, `TicketPriceServiceImpl` nhận `ObjectProvider<EntitlementService>` và dùng `DenyAllEntitlementService` khi chưa có bean nào. Khi Bảo thêm bản thật là một `@Service`, bản đó tự được dùng. Không dùng `@ConditionalOnMissingBean` trong cấu hình của người dùng vì thứ tự đánh giá không đảm bảo.

## 2. Thiết kế

`TicketPriceServiceImpl.getTimePassPrice(productCode, passengerId, requestedClass, onDate)`:
1. `day = onDate` nếu có, nếu không thì `LocalDate.now(clock.withZone(Asia/Ho_Chi_Minh))`.
2. Tra sản phẩm theo `productCode`. Không có, hoặc `isActive = false`, thì ném `TICKET_PRODUCT_NOT_FOUND`.
3. `entitled = false`. Chỉ khi cần mới hỏi `Entitlement`: sản phẩm có `allowsPriorityPrice`, `requestedClass` khác `STANDARD`, và `passengerId` khác null. Khi đó `entitled = entitlementService.hasValidPriorityEntitlement(passengerId, day)`.
4. `riderClass = RiderClassSelector.select(requestedClass, allowsPriority, entitled)`.
5. Tra `TicketPriceRepository` theo (sản phẩm, `riderClass`, `day`). Không có dòng thì ném `TICKET_PRICE_NOT_FOUND`, **không lùi về `STANDARD`** (Q2 a).
6. Trả `TicketPriceQuote`.

`RiderClassSelector.select(requested, allowsPriority, entitled)`:
- `requested == STANDARD`: trả `STANDARD`.
- `requested == null` (tự chọn): trả `PRIORITY` nếu `allowsPriority && entitled`, ngược lại `STANDARD`.
- `requested == PRIORITY`: trả `PRIORITY` nếu `allowsPriority && entitled`, ngược lại ném `AppException(PRIORITY_PRICE_NOT_ALLOWED)`.

Truy vấn native (tên cột theo `V06`, chưa đổi snake_case):
```
select p.* from tblTicketPrice p
where p.TicketProductId = :productId and p.RiderClass = :riderClass
  and p.ValidDuring @> cast(:onDate as date)
```
`EX_tblTicketPrice_Overlap` bảo đảm không quá một dòng.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Lý do |
|---|---|---|
| D1 | `passengerId` trống khi tự chọn hạng thì coi như không được xác nhận và trả `STANDARD`; yêu cầu `PRIORITY` rõ ràng với `passengerId` trống thì `PRIORITY_PRICE_NOT_ALLOWED` | Spec im lặng ở khách ẩn danh. Chọn phía an toàn, không cho giá thấp khi không biết khách là ai (Q1) |
| D2 | `Entitlement` không được hỏi khi không cần (sản phẩm không cho ưu tiên, hoặc yêu cầu `STANDARD`, hoặc không có `passengerId`) | Tránh gọi thừa sang module của Bảo; kết quả hạng giá không đổi |
| D3 | ~~Không ghi `passengerId` vào nhật ký~~ **Bỏ theo người dùng (27/10/2026):** nhật ký (log Spring và `tblSystemLog`) ghi cả `passengerId` để tiện kiểm tra, vì đây là bản demo | Người dùng quyết định; nhớ bỏ hoặc che trước khi chạy thật |

## 4. Test

| Việc | Giá trị |
|---|---|
| Scenario | `server/src/test/java/vn/unipass/fare/TicketPriceScenarioTest.java` (mới): dùng lại `FareScenarioSupport` (cùng package nên không phải sửa file của UNI-24). Có bản giả `EntitlementService` đăng ký `@Primary` trong test, "xác nhận" cho khách chọn trước vào ngày chọn trước. Ca T1 đến T16 |
| Scenario, bản mặc định | `server/src/test/java/vn/unipass/fare/TicketPriceDefaultEntitlementScenarioTest.java` (mới): không có bản giả, kiểm bản mặc định của production (T17) |
| Unit | `server/src/test/java/vn/unipass/service/calculator/RiderClassSelectorTest.java` (mới), hàng U1 đến U7 |
| Điều kiện chạy | `.env` và Postgres local. Người dùng gõ `unipass test TicketPriceScenarioTest,TicketPriceDefaultEntitlementScenarioTest,RiderClassSelectorTest`, rồi `unipass test` (cả bộ) |

Dữ liệu cố định của test lấy từ `V18` (UNI-23) và ticket: ngày 50.000; tuần 200.000; tháng 500.000 phổ thông, 250.000 ưu tiên. Dòng giá do test tự thêm dùng giá `999999` làm dấu để dọn.

## 5. API docs (`unipass-api-docs`)

Không thêm hay đổi endpoint (Q5). Bước 4 vẫn chạy `scripts/unipass.sh docs` để chắc `docs/api/` không đổi (`check=ok`, không có diff).

## 6. Overview (sau khi test đạt)

| File | Nội dung |
|---|---|
| chương 1 | Căn cứ: giá vé tháng ưu tiên bằng 50%, ai được hưởng, vì sao giá lưu thành dòng |
| chương 2 | Thiết kế: chọn hạng giá, giao diện `Entitlement` và bản giả, các lỗi |
| chương 3 | Cài đặt: các lớp, ca test và kết quả |
| `00-muc-luc.md` | Thêm một dòng |

`docs/report/` không cập nhật; chờ bạn chạy `unipass-gen-docs`.

## 7. Review (`unipass-review`)

Hạng mục CRITICAL phải có Answer: chọn hạng giá (Q1), không lùi về giá thường (Q2), điều kiện "còn hiệu lực" (Q3), bản mặc định không xác nhận ai (Q4). Kiểm tĩnh: không còn số `250000`, `500000`, `50000`, `200000` trong `server/src/main`; không có phép nhân hay chia để ra giá ưu tiên; không dùng `double`, `float`, `BigDecimal` cho tiền.

## 8. Câu hỏi còn mở

Không còn. Mọi mục CRITICAL có Answer hoặc nguồn.

## 9. Rủi ro

| Rủi ro | Cách xử lý |
|---|---|
| Bảo chưa biết chữ ký `EntitlementService` | Báo Bảo: `boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate)`; hợp đồng ở Javadoc (APPROVED, `EntitlementClass = PRIORITY`, `ValidFrom` ≤ ngày ≤ `ValidTo` hoặc `ValidTo` rỗng). Ghi vào `DELIVERY.md` |
| Hai ngữ cảnh Spring thêm cho test (bản giả và bản mặc định) làm cả bộ test chậm | Chấp nhận: mỗi ngữ cảnh vài giây |
| Bản thật của Bảo đặt tên bean khác hoặc có hai bean | `ObjectProvider.getIfAvailable` lấy bean duy nhất; hai bean gây lỗi khởi động rõ ràng, không im lặng |

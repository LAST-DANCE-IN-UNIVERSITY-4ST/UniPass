# Plan: UNI-30 — Đơn vé, thanh toán, phát hành vé

Status: `APPROVED` (auto-advance từ approve 1, 30/10/2026)
Spec: `.vibe/UNI-30/SPECS.md` (APPROVED 30/10/2026, Q1 đến Q10 có Answer)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Một migration mới `V19` (hai `SEQUENCE`, Q6 a). Không thư viện mới: sinh mã bằng JDK, JSON bằng `ObjectMapper` sẵn có, khóa chống trùng bằng `IdempotencyService` (UNI-29).
Số cố định: task này **không** tính cước hay phân bổ, nên không có ca cố định 8.595, hold/release hay 216.585 + 83.415. Số của task, lấy từ spec: vé tháng phổ thông 500.000 và ưu tiên 250.000 (`02-cong-nghe-va-demo.md` §3, srs-06 §4: ưu tiên bằng 50%); vé ngày 50.000, vé tuần 200.000 (cùng nguồn). Giới hạn: 1 vé mỗi dòng, 3 dòng mỗi đơn (Q5).

## 1. Files

| # | File (dưới `server/src/main/`) | Làm gì | Spec |
|---|---|---|---|
| F1 | `resources/db/migration/V19__sales_numbers.sql` (mới) | Hai `SEQUENCE`: số thứ tự đơn và số thứ tự vé. Không đổi hay bỏ bảng, cột nào. Quyền dùng sequence cho `unipass_app` đã có từ V13 (default privileges) | Q6 a |
| F2 | `java/vn/unipass/enums/{TicketOrderStatus,PassengerTicketStatus,AllocationStatus,OrderChannel}.java` (mới) | Giá trị đúng các CHECK của V08 | 1.5, 1.6, Q9 |
| F3 | `java/vn/unipass/entity/{TicketOrder,TicketOrderLine,PassengerTicket}.java` (mới) | Entity của ba bảng V08. `TicketOrderLine` khóa `bigint identity`. Id đơn và vé gán từ mã (không `@GeneratedValue`) vì sinh trước khi ghi DB | 1.1, 1.6, 1.7 |
| F4 | `java/vn/unipass/entity/{TicketProduct,TicketPrice,Payment}.java` (sửa, chỉ thêm cột ánh xạ) | `TicketProduct`: `ProductGroup`, `ValidityDays`, `ActivationPolicy`, `RequiresScopeRoute`, `RequiresIdentifiedHolder`, `AllocationMethod`. `TicketPrice`: `LegalDocumentId`. `Payment`: `TicketOrderId`. Không đổi cột nào đã ánh xạ | 1.4, 1.6, D11 |
| F5 | `java/vn/unipass/repository/{TicketOrderRepository,TicketOrderLineRepository,PassengerTicketRepository}.java`, `TicketNumberJdbcRepository.java` (mới) | Truy vấn; `TicketOrderRepository.findByIdForUpdate` (khóa dòng đơn); `TicketNumberJdbcRepository` lấy `nextval` của hai sequence | 1.4, 1.5, D4, Q6 |
| F6 | `java/vn/unipass/service/calculator/{TicketOrderCalculator,TicketNumbers}.java` (mới) | Hàm thuần: `lineAmount = quantity × unitPrice` (tràn số thì `INVALID_MONEY_AMOUNT`), tổng đơn, dấu vân tay của lệnh tạo đơn và thanh toán, `AllocationStatus` ban đầu; `TicketNumbers.orderNo` (`TO-YYYYMM-######`) và `ticketNo` (`TK-YYYYMM-#######`) | 1.1, 1.11, Q6, Q9 |
| F7 | `java/vn/unipass/dto/request/ticket/{CreateTicketOrderRequest,TicketOrderLineRequest,PayTicketOrderRequest}.java` (mới) | Kiểm dữ liệu vào: 1 đến 3 dòng, mỗi dòng 1 vé, mỗi sản phẩm một dòng (`@AssertTrue`), cách thanh toán | Q2, Q5 |
| F8 | `java/vn/unipass/dto/response/ticket/{TicketOrderResponse,TicketOrderLineResponse,PaymentResponse,PassengerTicketResponse,PayTicketOrderResponse}.java` (mới) | Kết quả trả về, cũng là nội dung lưu vào `tblIdempotencyKey` (JSON) | 1.2, 1.11, Q2 |
| F9 | `java/vn/unipass/service/TicketOrderService.java`, `service/impl/TicketOrderServiceImpl.java` (mới) | `createOrder`, `payOrder` (mục 2) | 1.1 đến 1.12, Q1 đến Q10 |
| F10 | `java/vn/unipass/controller/TicketOrderController.java` (mới), `config/OpenApiConfig.java` (sửa: thẻ `TicketOrder`, đường dẫn `/ticket-orders/**` vào nhóm `1-thu`), `constant/ResponseMessage.java` (sửa: hai thông điệp) | Hai endpoint (mục 5) | Q2, Q3 |
| F11 | `java/vn/unipass/exception/ErrorCode.java` (sửa) | Thêm `TICKET_ORDER_NOT_FOUND` 404, `TICKET_ORDER_NOT_PAYABLE` 409, `PAYMENT_METHOD_NOT_SUPPORTED` 400, `TICKET_PRODUCT_NOT_SELLABLE` 422 | Q1, Q2 |
| F12 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-30-don-ve-thanh-toan.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |
| F13 | `docs/api/thu.md`, `docs/api/openapi.json` (sinh lại) | Bước 4: `scripts/unipass.sh docs` | `unipass-api-docs` |

Không đụng: các migration cũ, `WalletService`, `RideWalletService`, `LedgerService`, `IdempotencyService`, `TicketPriceService`, `EntitlementService`, `SecurityConfig`, `docker-compose.yml`, `.env`, `.env.example`.

## 2. Thiết kế

**`createOrder(request, clientKey)`** (`@Transactional` do `IdempotencyService`; khóa loại `TICKET_ORDER`, mã phản hồi 201):
1. Người gọi = người đăng nhập (`CurrentUserService`). Tài khoản đi lại không có → `WALLET_NOT_FOUND`; người gọi không phải chủ → `UNAUTHORIZED` (`AccountOwnership`, như UNI-26); không `ACTIVE` → `WALLET_NOT_ACTIVE`.
2. `IdempotencyService.execute` bọc phần còn lại. Dấu vân tay = `tài khoản|MÃ:số lượng,…` sắp theo mã sản phẩm.
3. Với mỗi dòng: sản phẩm không có → `TICKET_PRODUCT_NOT_FOUND`; không phải `TIME_PASS` hoặc cần tuyến → `TICKET_PRODUCT_NOT_SELLABLE`; giá = `TicketPriceService.getTimePassPrice(mã, hành khách, trống, trống)` (UNI-25), giữ `ticketPriceId`, `riderClass`, `priceVnd`.
4. Tính `LineAmountVnd`, `SubtotalVnd`; `DiscountVnd = 0`; `TotalAmountVnd = SubtotalVnd`.
5. Ghi đơn: `Status = AWAITING_PAYMENT` (bỏ qua `DRAFT`, D2), `Channel = WEB` (D5), `BuyerTransitAccountId` và `HolderPassengerId` của người mua, `PlacedAt` theo `Clock`, `OrderNo` từ sequence, `IdempotencyKey` = SHA-256 hex của khóa lưu (Q3 a, D6), `PaidAmountVnd = 0`. Ghi các dòng với `RiderClassApplied`, `UnitPriceVnd`, `TicketPriceId`, `PassengerEntitlementId` trống (Q4).

**`payOrder(ticketOrderId, request, clientKey)`** (khóa loại `PAYMENT`, mã phản hồi 200):
1. Đơn không có → `TICKET_ORDER_NOT_FOUND`; người gọi không phải chủ tài khoản mua → `UNAUTHORIZED`. `method` khác `WALLET` → `PAYMENT_METHOD_NOT_SUPPORTED` (Q1 a). Dấu vân tay = `mã đơn|WALLET`.
2. Trong `execute`: khóa dòng đơn (`for update`, D4); đơn không còn `AWAITING_PAYMENT` → `TICKET_ORDER_NOT_PAYABLE` (409).
3. Ghi `tblPayment` (`TICKET_PURCHASE`, `WALLET`, `IN`, `SUCCEEDED`, số tiền = tổng đơn, `PaidAt`), rồi `LedgerService.post(TICKET_PURCHASE, DR, tổng đơn, LedgerSource.ofTicketOrder(mã đơn))` (D3; 05 §4.5, 06 §4.5). Thiếu số dư → `INSUFFICIENT_BALANCE` và cả transaction hoàn tác, không để lại dòng `FAILED` (Q8, UNI-29 Q4 b). Gắn `LedgerEntryId` vào dòng thanh toán.
4. Đơn → `PAID` (`PaidAmountVnd = tổng`, `PaidAt`), rồi phát vé và đơn → `ISSUED` (`IssuedAt`). Mỗi dòng N phát N vé: `PassengerTicketId = UUID.randomUUID()` sinh trước khi ghi (Q7 a, D7), `TicketNo` từ sequence, `Status = ISSUED`, `PricePaidVnd = UnitPriceVnd`, `ActivatedAt`, `ValidFrom`, `ValidTo` trống, `AllocationStatus` theo `AllocationMethod` (`NONE` → `NOT_REQUIRED`, còn lại `PENDING`), cửa sổ phân bổ trống (Q9), `LegalDocumentId` từ dòng giá, `TransitAccountId` và `PassengerId` của người mua, `FareMediumId` và `ScopeRouteId` trống.
5. Kết quả: đơn, dòng, dòng thanh toán, danh sách vé.

**Dịch vụ phát N vé, giới hạn ở lớp nhận yêu cầu** (Q5): `TicketOrderService` nhận số lượng bất kỳ ≥ 1; giới hạn 1 vé mỗi dòng, 3 dòng mỗi đơn, mỗi sản phẩm một dòng nằm ở `CreateTicketOrderRequest` (Jakarta Validation, `@Valid` ở controller). Test gọi thẳng dịch vụ với N = 3.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Vì sao | Nguồn |
|---|---|---|---|
| D1 | Thanh toán, `PAID`, phát vé và `ISSUED` trong cùng một transaction; không có lúc nào đơn `PAID` mà chưa có vé | Q8 chấp nhận; 06 §3 | Q8 |
| D2 | Đơn tạo thẳng ở `AWAITING_PAYMENT`; `DRAFT` và `ISSUING` không dùng | Q2 chấp nhận | Q2 |
| D3 | Dòng sổ cái gắn `TicketOrderId` (không gắn `PaymentId`) | 05 §4.5 mục 2: "`DR` loại `TICKET_PURCHASE` gắn `TicketOrderId`" | 05 |
| D4 | Khóa dòng đơn khi thanh toán, để hai lệnh thanh toán khác khóa cho cùng đơn chỉ có một thắng | Khóa chống trùng chỉ chặn cùng khóa; hai khóa khác nhau cùng đơn vẫn phải chỉ trừ tiền một lần | UP-SALE-05 |
| D5 | `Channel = WEB` cố định | Demo là một trang web (02 §1); Q2 chấp nhận | Q2 |
| D6 | Cột `tblTicketOrder.IdempotencyKey` chứa SHA-256 hex của khóa lưu `TICKET_ORDER:<người dùng>:<khóa client>` | Q3 a: duy nhất theo người dùng, vừa cột 80 | Q3 |
| D7 | Mã vé và mã đơn là `UUID.randomUUID()` (v4), lệch với tài liệu ghi UUIDv7 | Q7 a | Q7 |
| D8 | Sản phẩm không phải `TIME_PASS` hoặc cần tuyến bị từ chối `TICKET_PRODUCT_NOT_SELLABLE` (422) | Vé lượt, vé bổ sung, vé theo tuyến chưa làm (02 §6, 00 §3) | 02 §6 |
| D9 | `PassengerEntitlementId` của dòng đơn để trống; ghi đề xuất "xin Bảo thêm hàm trả mã quyền lợi" | Q4 chấp nhận | Q4 |
| D10 | `YYYYMM` của số đơn và số vé tính theo giờ Việt Nam | Giá và dòng giá cũng theo giờ Việt Nam (UNI-24 Q1, UNI-25 Q7) | UNI-25 |
| D11 | Chỉ thêm ánh xạ cột vào ba entity có sẵn; không đổi cột nào đã ánh xạ, không đổi schema | `ddl-auto=validate` chỉ kiểm cột đã ánh xạ | V06, V08 |
| D12 | Mã phản hồi lưu cùng khóa: 201 cho tạo đơn, 200 cho thanh toán | `IdempotencyRequest.responseCode` (UNI-29 D6) | UNI-29 |
| D13 | Header `Idempotency-Key` đọc ở mức tùy chọn để thiếu header nhận `IDEMPOTENCY_KEY_INVALID` (400) trong cùng khuôn lỗi | `IdempotencyKeys.storedKey` đã kiểm rỗng | Q3, UNI-29 Q2 (3) |

## 4. Test

| Việc | Giá trị |
|---|---|
| Scenario | `server/src/test/java/vn/unipass/wallet/TicketSalesScenarioSupport.java` (mới, kế thừa `WalletScenarioSupport`; bean `EntitlementService` giả cho khách ưu tiên, như UNI-25; khôi phục bảng giá sau mỗi test) và `TicketOrderScenarioTest.java`, `TicketOrderHttpScenarioTest.java` (mới): ca T1 đến T18 (T19 là review tĩnh). Không sửa `WalletScenarioSupport` |
| Unit | `service/calculator/TicketOrderCalculatorTest.java`, `TicketNumbersTest.java`, `dto/request/ticket/CreateTicketOrderRequestTest.java` (mới, không Spring), hàng U1 đến U7 |
| Lệnh | `scripts/unipass.sh test TicketOrderScenarioTest,TicketOrderHttpScenarioTest,TicketOrderCalculatorTest,TicketNumbersTest,CreateTicketOrderRequestTest` |
| Điều kiện chạy | `.env` và Postgres local (`node scripts/init-env.mjs`, `docker compose up -d postgres`). Migration V19 chạy cùng Flyway khi ứng dụng khởi động |

**Lệch kế hoạch (bước 4):** `server/src/test/java/vn/unipass/SchemaMigrationTest.java` không nằm trong danh sách; phiên bản migration mong đợi đổi từ `18` sang `19` vì V19 (Q6 a). Người dùng đồng ý ngày 30/10/2026. Các file test của task nằm ở package `wallet`, không phải `sales`.

## 5. API docs (`unipass-api-docs`)

| Endpoint | Quyền | Mã trả về | Lỗi nghiệp vụ cần ghi |
|---|---|---|---|
| `POST /ticket-orders` (header `Idempotency-Key`) | `TICKET:PURCHASE`, chủ tài khoản | 201 | 400 (dữ liệu, khóa sai), 403, 404 (`WALLET_NOT_FOUND`, `TICKET_PRODUCT_NOT_FOUND`, `TICKET_PRICE_NOT_FOUND`), 409 (`IDEMPOTENCY_CONFLICT`), 422 (`WALLET_NOT_ACTIVE`, `TICKET_PRODUCT_NOT_SELLABLE`) |
| `POST /ticket-orders/{ticketOrderId}/payments` (header `Idempotency-Key`) | `TICKET:PURCHASE`, chủ tài khoản mua | 200 | 400 (`PAYMENT_METHOD_NOT_SUPPORTED`, khóa sai), 403, 404 (`TICKET_ORDER_NOT_FOUND`), 409 (`IDEMPOTENCY_CONFLICT`, `TICKET_ORDER_NOT_PAYABLE`), 422 (`INSUFFICIENT_BALANCE`, `WALLET_NOT_ACTIVE`) |

Thẻ `TicketOrder`, nhóm `1-thu`, mô tả bằng tiếng Anh. Sinh lại `docs/api/thu.md` và `openapi.json` ở bước 4.

## 6. Overview (sau khi test đạt)

Ba file ở F12 và dòng mới trong `docs/overview/00-muc-luc.md`. Báo cáo luận văn (`docs/report/`) không cần sửa trong task này.

## 7. Thứ tự làm

F1 → F2 → F4 → F3 → F11 → F6 → F5 → F7 → F8 → F9 → F10 (bước 3). Test viết ở bước 4. Không làm bước nào ngoài danh sách trên.

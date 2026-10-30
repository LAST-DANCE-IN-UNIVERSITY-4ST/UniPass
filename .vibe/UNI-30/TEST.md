# Tests: UNI-30

Status: `APPROVED` (auto-advance từ approve 1, 30/10/2026)

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V19), database `unipass_wallet_test` (dùng lại `WalletScenarioSupport`). Mỗi ca dùng người dùng, ví và khóa client riêng (UUID ngẫu nhiên), không dọn giữa các ca. Ca đổi bảng giá (T4) khôi phục bảng giá ở `@AfterEach`.
- "Hành khách" = người dùng `PASSENGER` mới có một tài khoản đi lại `ACTIVE`; "ví B" nạp sẵn số tiền ghi ở từng ca. "Khách ưu tiên" = hành khách mà bean `EntitlementService` giả của test trả đúng cho `hasValidPriorityEntitlement` (Q4, như UNI-25); khách thường thì bean trả sai.
- Số tiền (spec): vé ngày 50.000; vé tuần 200.000; vé tháng 500.000 phổ thông và 250.000 ưu tiên (`02-cong-nghe-va-demo.md` §3; srs-06 §4: ưu tiên bằng 50%). Số tiền là đầu vào, không có công thức nào được tính lại trong test.
- Khóa chống trùng gửi qua header `Idempotency-Key`; mã đơn và mã vé có dạng `TO-YYYYMM-######` và `TK-YYYYMM-#######` (Q6).
- "Qua dịch vụ" = gọi thẳng `TicketOrderService` (không qua `@Valid` của controller); "qua HTTP" = đăng nhập hành khách rồi gọi endpoint.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.1, 1.2, 1.3, Q3, Q4 | function | Qua HTTP. Khách ưu tiên tạo đơn một dòng `MULTI_MONTH`, số lượng 1 | 201. Đơn `AWAITING_PAYMENT`, `Channel = WEB`, `CurrencyCode = VND`, `SubtotalVnd = 250000`, `DiscountVnd = 0`, `TotalAmountVnd = 250000`, `PaidAmountVnd = 0`, `OrderNo` khớp `TO-\d{6}-\d{6,}`. Một dòng: `LineNo = 1`, `RiderClassApplied = PRIORITY`, `UnitPriceVnd = 250000`, `LineAmountVnd = 250000`, `TicketPriceId` là dòng giá ưu tiên, `PassengerEntitlementId` trống. `IdempotencyKey` của đơn dài 64 ký tự hex. Chưa có dòng thanh toán, vé hay dòng sổ nào | Đạt (30/10/2026) |
| T2 | 1.2, 1.3 | function | Qua HTTP. Khách thường tạo đơn một dòng `MULTI_MONTH` | `RiderClassApplied = STANDARD`, `UnitPriceVnd = 500000`, `TotalAmountVnd = 500000` | Đạt (30/10/2026) |
| T3 | 1.4 đến 1.8, UP-SALE-03, ticket "Xong khi" | function | Qua HTTP. Khách ưu tiên có ví 600.000 đồng tạo đơn `MULTI_MONTH` rồi thanh toán bằng `WALLET` | 200. Một dòng `tblPayment`: `Purpose = TICKET_PURCHASE`, `Method = WALLET`, `Direction = IN`, `Status = SUCCEEDED`, `AmountVnd = 250000`, gắn mã đơn, có `LedgerEntryId`. Một dòng sổ `TICKET_PURCHASE` `DR` 250000 gắn `TicketOrderId` của đơn (không gắn `PaymentId`). Số dư 350.000. Đơn `ISSUED`: `PaidAmountVnd = 250000`, `PaidAt` và `IssuedAt` có giá trị. Đúng một vé: `Status = ISSUED`, `PricePaidVnd = 250000`, `RiderClassApplied = PRIORITY`, sản phẩm `MULTI_MONTH`, `TransitAccountId` và `PassengerId` của người mua, `ActivatedAt`, `ValidFrom`, `ValidTo` trống, `AllocationStatus = PENDING`, cửa sổ phân bổ trống, `FareMediumId` và `ScopeRouteId` trống, `LegalDocumentId` bằng của dòng giá, `TicketNo` khớp `TK-\d{6}-\d{7,}`, `PurchasedAt` có giá trị | Đạt (30/10/2026) |
| T4 | 1.2, UP-SALE-02, ticket "Xong khi" | function | Hành khách thường tạo đơn `MULTI_MONTH` lúc giá 500.000. Sau đó quản trị đóng dòng giá hiện hành và thêm dòng giá mới 600.000 hiệu lực từ hôm nay (khôi phục sau test). Hành khách thanh toán đơn. Một hành khách thường khác tạo đơn mới | Đơn cũ: dòng đơn vẫn `UnitPriceVnd = 500000`, tổng 500000; thanh toán trừ đúng 500000 (dòng sổ `DR` 500000), vé `PricePaidVnd = 500000`. Đơn mới: `UnitPriceVnd = 600000` | Đạt (30/10/2026) |
| T5 | 1.1, 1.6 | function | Qua dịch vụ. Hành khách thường tạo đơn hai dòng `MULTI_DAY` (số lượng 1) và `MULTI_WEEK` (số lượng 1), ví 600.000, rồi thanh toán | Dòng 1 và 2 (`LineNo`); `SubtotalVnd = 250000` (50000 + 200000); một dòng sổ `DR` 250000; hai vé, mỗi vé thuộc đúng dòng của nó (`TicketOrderLineId`), `PricePaidVnd` 50000 và 200000; số dư 350.000 | Đạt (30/10/2026) |
| T6 | 1.6, 1.7, Q5, ticket "phát N vé" | function | Qua dịch vụ (bỏ qua giới hạn của lớp nhận yêu cầu). Hành khách thường tạo đơn một dòng `MULTI_DAY` số lượng 3, ví 600.000, rồi thanh toán | `LineAmountVnd = 150000` (3 × 50000). Đúng 3 vé, mỗi vé `PricePaidVnd = 50000`, `PassengerTicketId` đôi một khác nhau, `TicketNo` đôi một khác nhau. Một dòng sổ `DR` 150000. Số dư 450.000. Đơn `ISSUED` | Đạt (30/10/2026) |
| T7 | Q5, 1.1 | function | Qua HTTP. Tạo đơn với: (a) số lượng 2; (b) bốn dòng; (c) hai dòng cùng `MULTI_DAY`; (d) không có dòng; (e) số lượng 0 | Cả năm: 400, không có đơn nào được thêm | Đạt (30/10/2026) |
| T8 | 1.11, UP-SALE-05, Q3 | function | Qua HTTP. Tạo đơn hai lần cùng `Idempotency-Key` và cùng nội dung. Rồi cùng khóa nhưng đổi sản phẩm | Lần hai: 201 với đúng `ticketOrderId` và `OrderNo` của lần một; chỉ một đơn và một dòng đơn trong cơ sở dữ liệu của hành khách này. Cùng khóa khác nội dung: 409, không thêm đơn | Đạt (30/10/2026) |
| T9 | 1.11, UP-SALE-05, ticket "Xong khi" | function | Qua HTTP. Khách ưu tiên (ví 600.000) có một đơn `AWAITING_PAYMENT`. Gọi thanh toán hai lần với cùng `Idempotency-Key` | Lần hai trả đúng kết quả lần một (cùng `paymentId`, cùng danh sách vé). Chỉ một dòng `tblPayment`, một dòng sổ `DR`, một vé; số dư 350.000 | Đạt (30/10/2026) |
| T10 | 1.5, Q2 | function | Qua HTTP. Đơn đã `ISSUED` (T3). Gọi thanh toán lần nữa với **khóa khác** | 409 `TICKET_ORDER_NOT_PAYABLE`. Không thêm dòng thanh toán, dòng sổ hay vé; số dư không đổi | Đạt (30/10/2026) |
| T11 | 1.4, Q8, UNI-29 Q4 b | function | Qua HTTP. Hành khách thường có ví 100.000, đơn `MULTI_MONTH` 500.000. Thanh toán với khóa `K` → bị từ chối. Nạp thêm 500.000. Thanh toán lại với cùng `K` | Lần một: 422 `INSUFFICIENT_BALANCE`; đơn vẫn `AWAITING_PAYMENT`; không có dòng `tblPayment` (kể cả `FAILED`), vé, dòng sổ; số dư 100.000. Lần hai: 200, đơn `ISSUED`, một dòng sổ `DR` 500000, một vé, số dư 100.000 | Đạt (30/10/2026) |
| T12 | 1.10 | function | Qua HTTP. Hành khách B gọi tạo đơn trên tài khoản của A. B thanh toán đơn của A. Gọi thanh toán đơn không có. Chưa đăng nhập gọi cả hai endpoint. Hành khách thiếu quyền `TICKET:PURCHASE` gọi tạo đơn | 403 (B tạo đơn), 403 (B thanh toán), 404 `TICKET_ORDER_NOT_FOUND`, 401, 403. Không có đơn, thanh toán hay dòng sổ nào được thêm | Đạt (30/10/2026) |
| T13 | 1.4 | function | Qua HTTP. Hành khách có tài khoản `SUSPENDED` tạo đơn | 422 `WALLET_NOT_ACTIVE`; không có đơn | Đạt (30/10/2026) |
| T14 | 1.4, Q1 a | function | Qua HTTP. Thanh toán đơn với `method = PAYMENT_GATEWAY` | 400 `PAYMENT_METHOD_NOT_SUPPORTED`; đơn vẫn `AWAITING_PAYMENT`; không có dòng thanh toán, vé hay dòng sổ | Đạt (30/10/2026) |
| T15 | 1.2, D8 | function | Qua HTTP. Tạo đơn với mã sản phẩm không có (`NO_SUCH_PRODUCT`) | 404 `TICKET_PRODUCT_NOT_FOUND`; không có đơn | Đạt (30/10/2026) |
| T16 | 1.11, Q3 | function | Qua HTTP. Tạo đơn không gửi header `Idempotency-Key`, rồi gửi header rỗng, rồi gửi khóa 71 ký tự | Cả ba: 400 `IDEMPOTENCY_KEY_INVALID`; không có đơn | Đạt (30/10/2026) |
| T17 | Q6, 1.7 | function | Qua dịch vụ. Bốn luồng cùng lúc tạo đơn, mỗi luồng một khóa khác nhau (cùng hành khách) | Bốn đơn có `OrderNo` đôi một khác nhau, không lỗi trùng; thanh toán bốn đơn cho bốn `TicketNo` đôi một khác nhau | Đạt (30/10/2026) |
| T18 | UP-SALE-05, D4 | function | Qua dịch vụ. Khách ưu tiên (ví 600.000) có một đơn. Bốn luồng cùng lúc thanh toán đơn, mỗi luồng một khóa khác nhau | Đúng một luồng thành công; ba luồng còn lại nhận `TICKET_ORDER_NOT_PAYABLE` hoặc `IDEMPOTENCY_CONFLICT`. Một dòng sổ `DR`, một vé, số dư 350.000 | Đạt (30/10/2026) |
| T19 | UP-SALE-01, Q6, D11 | function | Review tĩnh: `ls` thư mục migration; đọc `V19`; `grep` mã nguồn | Migration mới duy nhất là `V19`, chỉ có `create sequence`, không `drop`, `alter table`, `rename`; không controller nào chứa chuỗi `/api/v1`; không controller gọi repository; không số tiền nào dùng `double` hoặc `float`; không biến cấu hình mới. Result ghi kết quả lệnh | Đạt (30/10/2026): migration mới duy nhất V19, chỉ `create sequence`; controller không chứa `/api/v1`, không gọi repository; không `double`/`float` ở số tiền; không biến cấu hình mới |

## Unit behaviors

Hàng U1 đến U5 nằm trong `TicketOrderCalculatorTest` và `TicketNumbersTest`; U6 trong `CreateTicketOrderRequestTest`; U7 trong `TicketOrderCalculatorTest`. Tất cả là hàm thuần hoặc kiểm tra dữ liệu bằng Jakarta Validation, không Spring, không cơ sở dữ liệu.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.1 | Số lượng 3, giá 50.000; số lượng 1, giá 250.000; số lượng 1 và giá `Long.MAX_VALUE` rồi nhân số lượng 2 | Tính tiền dòng | 150.000; 250.000; trường hợp tràn: `INVALID_MONEY_AMOUNT` | 06 §4.3 (`LineAmountVnd = Quantity × UnitPriceVnd`); số tiền từ 02 §3 | Tràn số âm thầm thay vì báo lỗi; làm tròn |
| U2 | 1.1 | Hai dòng 50.000 và 200.000, giảm giá 0; giảm giá 50.000 | Tính tổng đơn | Tạm tính 250.000, tổng 250.000; tạm tính 250.000, tổng 200.000 | 06 §4.2 (`TotalAmountVnd = SubtotalVnd − DiscountVnd`) | Quên trừ giảm giá; cộng nhầm |
| U3 | Q6, 1.7 | Tháng 2026-10, số thứ tự 1; số thứ tự 123; số thứ tự 1.234.567 | Dựng `OrderNo` | `TO-202610-000001`; `TO-202610-000123`; `TO-202610-1234567` (dài ra, không cắt) | 06 §3 (`TO-YYYYMM-######`) | Cắt số khi vượt 6 chữ số; sai thứ tự năm tháng |
| U4 | Q6 | Tháng 2026-10, số thứ tự 1; số thứ tự 12.345.678 | Dựng `TicketNo` | `TK-202610-0000001`; `TK-202610-12345678` (dài ra) | Q6 (`TK-YYYYMM-#######`) | Cắt số; lệch độ rộng với `OrderNo` |
| U5 | Q9 | `AllocationMethod` là `PRORATA_DTI`, `DIRECT_TO_SCOPE_ROUTE`, `NONE` | Tính `AllocationStatus` ban đầu | `PENDING`, `PENDING`, `NOT_REQUIRED` | Q9 a | Phát vé `NOT_REQUIRED` cho sản phẩm cần phân bổ |
| U6 | Q5 | Yêu cầu: 1 dòng số lượng 1; số lượng 2; 4 dòng; 2 dòng cùng sản phẩm; không có dòng; số lượng 0; mã sản phẩm rỗng | Kiểm tra bằng Jakarta Validation | Chỉ yêu cầu đầu hợp lệ; sáu yêu cầu còn lại vi phạm | Q5 (1 vé mỗi dòng, 1 đến 3 dòng, mỗi sản phẩm một dòng) | Hạn mức sai một đơn vị; quên kiểm trùng sản phẩm |
| U7 | 1.11, Q7 của UNI-29 | Hai lệnh tạo đơn cùng tài khoản và cùng dòng nhưng liệt kê theo thứ tự khác nhau; một lệnh khác số lượng | Dựng dấu vân tay | Hai lệnh đầu cho cùng chuỗi `tài khoản|MULTI_DAY:1,MULTI_MONTH:1`; lệnh thứ ba khác | UNI-29 Q7 a (dấu vân tay nối các trường theo thứ tự cố định) | Hai lệnh cùng nghĩa bị coi là khác nhau vì sắp xếp |

## Unit-test run

| Lệnh | Ngày | Kết quả |
|---|---|---|
| `scripts/unipass.sh test` (cả bộ) | 30/10/2026 | 417 test, 0 lỗi, 0 bỏ qua (371 cũ + 46 mới của UNI-30; `SchemaMigrationTest` đổi phiên bản mong đợi 18 thành 19 theo V19) |

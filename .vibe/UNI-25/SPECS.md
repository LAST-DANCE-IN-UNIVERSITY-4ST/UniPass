# Spec: UNI-25 — Tra giá vé thời gian theo đối tượng

Status: `APPROVED` (27/10/2026, "approve 1")
Database: `docs/database/04-fare-product-catalog.md` (§4.4, §4.5), `docs/database/06-ticket-sales.md` §6 mục 1, `docs/database/03-passenger-identity-entitlement.md` (§4.4, §4.5)
SRS: `docs/specs/tuan-anh/srs-04-gia.md` UP-FARE-05; `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-02, UP-SALE-03. Giao diện: `docs/specs/architecture/03-giao-dien-module.md` dòng `Entitlement`
P0: có. `tblTicketProduct` và `tblTicketPrice` nằm trong `docs/database/00-danh-gia-va-pham-vi.md` §3 và đã có dữ liệu từ UNI-23 (V18).

## 1. Behavior

1.1 Có một hàm tra giá vé thời gian theo sản phẩm, hạng giá (`RiderClass`: `STANDARD` hoặc `PRIORITY`) và ngày. Giá lấy từ `tblTicketPrice`, không viết cứng trong mã (04 §1; ticket; UP-FARE-05). Hình dạng tham số và việc ai chọn hạng giá: Q1.

1.2 Dòng giá được chọn theo ba khóa: sản phẩm, `RiderClass`, và ngày nằm trong `ValidDuring` (04 §4.5: "vé tháng tìm `(Product, RiderClass)`"; 06 §6 mục 1: `now() <@ ValidDuring`; UP-FARE-05). `EX (TicketProductId =, RiderClass =, ValidDuring &&)` bảo đảm tối đa một dòng khớp.

1.3 Vé ngày và vé tuần chỉ có hạng `STANDARD` (04 §4.5). `AllowsPriorityPrice` chỉ true với vé tháng (04 §4.4; V18).

1.4 `PRIORITY` chỉ được dùng khi hai điều cùng đúng: sản phẩm có `AllowsPriorityPrice = true`, và `Entitlement` xác nhận khách có đối tượng ưu tiên còn hiệu lực tại ngày đó (ticket; 06 §6 mục 1; UP-SALE-03). Điều kiện "còn hiệu lực" xác định ở Q3. Khi không đủ điều kiện, xử lý theo Q1.

1.5 Giá ưu tiên là một dòng riêng trong `tblTicketPrice` (04 §4.5, V18), không tính trong mã bằng cách nhân 0,5. Mã chỉ đọc số (250.000), và test kiểm 250.000 bằng một nửa dòng `STANDARD` của chính sản phẩm đó (500.000) (ticket "bằng 50% giá thường"; UP-SALE-03). Khi có `AllowsPriorityPrice` mà thiếu dòng `PRIORITY` tại ngày: Q2.

1.6 Giá là số nguyên VND (`long`). Số thực không bao giờ xuất hiện (CLAUDE.md "Locked business rules").

1.7 Kết quả mang đủ để chốt giá lên dòng đơn: mã dòng giá (`TicketPriceId`), sản phẩm, hạng giá thực áp, số tiền, ngày (UP-SALE-02: giá trên dòng đơn chốt lúc đặt; 06 §6 mục 1: snapshot). Hình dạng chi tiết: Q5.

1.8 `Entitlement` là giao diện do Bảo cung cấp, Tuấn Anh dùng (03 dòng `Entitlement`). Task này viết giao diện và một bản giả (03 §3: "bên dùng viết bản giả trong test"). Bản giả không đặt số tiền mới (03 §3). Chỗ đặt bản giả và việc nối vào ứng dụng thật: Q4.

1.9 Không có dòng giá hoặc sản phẩm không dùng được thì báo lỗi rõ, không trả 0 đồng và không đoán giá (cùng nguyên tắc UNI-24 Q4). Mã lỗi và HTTP: Q6.

1.10 Công thức và quy tắc chọn hạng nằm ở một nơi trong backend Spring Boot (CLAUDE.md; ADR-0003). Next.js và FastAPI không tra giá.

## 2. Out of scope

- Tạo đơn, dòng đơn, phát hành vé, thanh toán (`tblTicketOrder`, `tblPassengerTicket`; UP-SALE-01, 02 phần ghi, 05 trở đi).
- Bản thật của `Entitlement` đọc `tblPassengerEntitlement` (Bảo, module Đo).
- Duyệt đối tượng ưu tiên, giá `FREE`, vé miễn phí, vé tập thể giảm 30% (03 §4.4: nằm ngoài phạm vi).
- Giá vé tháng metro một tháng theo QĐ 3553 (280.000 / 140.000, UP-FARE-07): UNI-23 chưa nạp, task này không nạp.
- Vé dài hạn 2 đến 12 tháng và quy tắc "không nhân giá một tháng" (UP-FARE-05 phần sau): chưa có dữ liệu để tra.
- Endpoint HTTP (xem Q5).

## 3. Data

| Bảng | Ghi | Ghi chú |
|---|---|---|
| `tblTicketPrice` | Đọc | 04 §4.5. Cần entity và repository mới. Cột `ValidDuring` (daterange) lọc bằng SQL như `tblFareRule` ở UNI-24 |
| `tblTicketProduct` | Đọc | 04 §4.4. Cần `ProductCode`, `AllowsPriorityPrice`, `IsActive` |
| `tblPassengerEntitlement`, `tblEntitlementType` | Không đọc | Của Bảo. Chỉ qua giao diện `Entitlement` (03 §3: không gọi repository hay entity của bên cung cấp) |

Không thêm migration. Không đổi dữ liệu seed.

## 4. Questions

| Id  | Docs checked                                                                                                                | Question                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | Answer              |
| --- | --------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------- |
| Q1  | ticket ("theo (sản phẩm, `RiderClass`, ngày)"); 06 §6 mục 1 ("nếu có `PRIORITY` ... dùng `PRIORITY`; ngược lại `STANDARD`") | **CRITICAL.** Hai văn bản nói hơi khác nhau, nên cần chốt. Ai chọn hạng giá? **(a)** Hàm tự chọn: người gọi chỉ đưa (mã sản phẩm, `passengerId`, ngày). Hàm dùng `PRIORITY` nếu sản phẩm cho phép và `Entitlement` xác nhận, ngược lại `STANDARD`. Đúng với 06 §6 mục 1 và là điều bán vé cần (UP-SALE-03). **(b)** Người gọi chọn hạng: đưa (mã sản phẩm, `riderClass`, `passengerId`, ngày). `STANDARD` tra thẳng. `PRIORITY` mà chưa xác nhận hoặc sản phẩm không cho phép thì **báo lỗi**, không tự chuyển sang `STANDARD`. Đúng với câu chữ của ticket. **(c)** Cả hai: `riderClass` có thể để trống (tự chọn như (a)); nếu điền `PRIORITY` thì như (b). Đề xuất (c), vì có đủ cả hai cách dùng và không im lặng tính sai giá                                                 | c                   |
| Q2  | 04 §4.4 (`AllowsPriorityPrice`), §4.5; V18                                                                                  | **CRITICAL.** Sản phẩm có `AllowsPriorityPrice = true`, khách đã được xác nhận, nhưng **không có dòng giá** `PRIORITY` tại ngày hỏi (ví dụ ngày trước 27/06/2025, hoặc dòng đã bị đóng). **(a)** Báo lỗi 404, không tính tiền. **(b)** Lùi về giá `STANDARD`. Đề xuất (a): lùi về giá thường là tính sai tiền cho người được giảm                                                                                                                                                                                                                                                                                                                                                                                                                                                  | a                   |
| Q3  | 03 §4.4, §4.5 (`ApprovalStatus`, `ValidFrom`, `ValidTo`, `EntitlementClass`)                                                | **CRITICAL.** "Còn hiệu lực" của `Entitlement` nghĩa là: có dòng `tblPassengerEntitlement` với `ApprovalStatus = APPROVED`, loại đối tượng có `EntitlementClass = PRIORITY` (học sinh, sinh viên, công nhân khu công nghiệp), `ValidFrom` không muộn hơn ngày hỏi, và (`ValidTo` rỗng hoặc ngày hỏi chưa quá `ValidTo`). Đối tượng `FREE` (người cao tuổi, trẻ em, người có công, ...) **không** cho giá ưu tiên. Đồng ý? Ngày đúng bằng `ValidTo` còn hiệu lực hay đã hết? Tài liệu 03 §4.5 không nói rõ (cột `date`, nhưng ràng buộc dùng `daterange(ValidFrom, ValidTo)` mặc định loại trừ cận trên). Đề xuất: **còn hiệu lực đến hết ngày** `ValidTo` (cận trên tính cả ngày đó). Giao diện đề xuất: `boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate)` | Đồng ý theo đề xuất |
| Q4  | 03 §3 ("bên dùng viết bản giả trong test"); ứng dụng cần một bean `Entitlement` để khởi động                                | Bản giả đặt ở đâu và ứng dụng thật chạy với gì khi Bảo chưa xong? **(a)** Giao diện nằm ở tầng `service` (chốt ở PLAN, Bảo đọc để cài bản thật). Trong mã production có một bản mặc định chỉ tự dùng khi chưa có bản thật (`@ConditionalOnMissingBean`) và **trả "không xác nhận" cho mọi khách**, nên chưa ai được giá ưu tiên cho đến khi Bảo nối bản thật. Bản giả "xác nhận" cho khách chọn trước nằm trong test. **(b)** Không có bản mặc định ở production: ứng dụng không khởi động cho đến khi Bảo xong (làm hỏng mọi người). **(c)** Bản mặc định ở production trả "xác nhận" cho một khách demo. Đề xuất (a): an toàn (không ai nhận giá thấp sai) và không chặn ai                                                                                                      | a                   |
| Q5  | 03 (giao diện Java trong process, không HTTP); UP-SALE-02, UP-SALE-03                                                       | Có endpoint HTTP không? **(a)** Không. Chỉ là hàm trong `service` cho phần bán vé (UP-SALE-02) dùng, như `quoteByFareRuleId` ở UNI-24. Không đổi `docs/api`. **(b)** Có thêm `GET /api/v1/ticket-prices` công khai để app xem giá. Khi đó phải chốt ai được gọi và `passengerId` lấy từ phiên đăng nhập. Đề xuất (a). Kết quả trả về (cho cả hai): mã dòng giá, mã sản phẩm, hạng giá thực áp, số tiền VND (`long`), ngày. Đồng ý?                                                                                                                                                                                                                                                                                                                                                 | Đồng ý              |
| Q6  | `ErrorCode` hiện có; UNI-24 Q4                                                                                              | Lỗi nào, HTTP nào? Đề xuất: sản phẩm không có hoặc `IsActive = false` thì `TICKET_PRODUCT_NOT_FOUND` (404); không có dòng giá tại ngày thì `TICKET_PRICE_NOT_FOUND` (404); yêu cầu `PRIORITY` rõ ràng mà không đủ điều kiện (chỉ khi Q1 là (b) hoặc (c)) thì `PRIORITY_PRICE_NOT_ALLOWED` (422). Thông báo tiếng Việt. Đồng ý?                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Đồng ý              |
| Q7  | UNI-24 Q1 (D5); 06 §6 mục 1                                                                                                 | Ngày không truyền thì lấy hôm nay theo giờ Việt Nam (`Asia/Ho_Chi_Minh`), giống `FareQuote`. Khóa tra sản phẩm là mã sản phẩm (`MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH`), không phải số `TicketProductId`. Đồng ý?                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Đồng ý              |
| Q8  | `unipass-spring-boot` (phân tầng); 03 §3                                                                                    | Tên và vị trí: giao diện `TicketPriceService` (Thu, Tuấn Anh) với hàm `getTimePassPrice(...)`, và giao diện `EntitlementService` (Bảo cung cấp) ở `service`. Kết quả `TicketPriceQuote`. Hai enum `RiderClass` (`STANDARD`, `PRIORITY`, đúng CHECK của dữ liệu). Hợp lý, hay bạn muốn tên khác? Cần báo Bảo tên và chữ ký của `EntitlementService`                                                                                                                                                                                                                                                                                                                                                                                                                                 | Hợp lý              |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (202 test đạt, 27/10/2026; U1 đến U7 và T1 đến T20 đạt; không có Blocker hay Major)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.1 hàm tra giá theo sản phẩm, hạng giá, ngày; giá từ bảng | `TicketPriceServiceImpl.getTimePassPrice`, `TicketPriceRepository.findActive` | T1, T2, T10, T18 | Có mã, chưa chạy. Không còn 250000/500000/50000/200000 trong `server/src/main` | Đạt |
| §1.2 chọn dòng theo sản phẩm, hạng, ngày | `TicketPriceRepository.findActive` | T10, T12, T14 | Có mã, chưa chạy | Đạt |
| §1.3 vé ngày, tuần chỉ `STANDARD` | `RiderClassSelector`, `TicketProduct.allowsPriorityPrice` | T8, T9, U3, U7 | Có mã, chưa chạy | Đạt |
| §1.4 `PRIORITY` chỉ khi sản phẩm cho phép và `Entitlement` xác nhận | `RiderClassSelector.select`, `TicketPriceServiceImpl.isEntitled` | T1, T4 đến T7, T16, U1 đến U7 | Có mã, chưa chạy | Đạt |
| §1.5 giá ưu tiên là dòng riêng, 250.000 = 50% của 500.000; thiếu dòng thì lỗi | `findActive`; không có phép tính giá | T3, T11, T18 | Có mã, chưa chạy. Không có phép nhân hay chia | Đạt |
| §1.6 giá `long`, không số thực | `TicketPrice.priceVnd` là `Long` | T18 | Đạt khi đọc tĩnh | Đạt |
| §1.7 kết quả mang `ticketPriceId` để chốt giá | `TicketPriceQuote` | T1 | Có mã, chưa chạy | Đạt |
| §1.8 giao diện `Entitlement`, bản giả, bản mặc định | `EntitlementService`, `DenyAllEntitlementService` | T16, T17 | Có mã, chưa chạy | Đạt |
| §1.9 thiếu dòng giá hoặc sản phẩm thì báo lỗi, không trả 0 | `ErrorCode` (3 mã mới) | T11, T12, T13 | Có mã, chưa chạy | Đạt |
| §1.10 một quy tắc, một nơi | `RiderClassSelector` | T18 (review) | Đạt khi đọc tĩnh | Đạt |
| Q7 ngày trống = hôm nay giờ Việt Nam | `TicketPriceServiceImpl` (`Clock`) | T15 | Có mã, chưa chạy | Đạt |
| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: phân tầng service, calculator, repository, entity; mỗi hàm một chú thích; `AppException(ErrorCode)`; log `@Slf4j` và `tblSystemLog`; không `float`, `double`, `BigDecimal` cho tiền | Đạt |
| Logic | Đạt khi đọc tĩnh: bảng chọn hạng của `RiderClassSelector` đối chiếu từng dòng với Q1 (c), Q2 (a) | Đạt |
| Ca trong TEST.md | Chưa chạy | Đạt: T1 đến T20 |
| Unit test | Chưa chạy | Đạt: U1 đến U7 |

Ghi chú: người dùng chạy lại sau review ngày 27/10/2026, 34 test của ba lớp và 202 test cả bộ đều đạt.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| (không có) | | Mọi mục CRITICAL (chọn hạng Q1, không lùi giá Q2, điều kiện hiệu lực Q3, bản mặc định Q4) đã có Answer | Q1 đến Q4 | | | |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `TicketPriceServiceImpl.java:47`, `:63` | PLAN D3 (bỏ) | Mã hành khách (UUID) được ghi vào log Spring và vào `tblSystemLog` ở mọi lần tra giá. Người dùng đã quyết định cho bản demo | Chấp nhận theo người dùng (27/10/2026); che hoặc bỏ trước khi chạy thật |
| F2 | Minor | Xác nhận | `TicketPriceScenarioTest.java` | D1 (yêu cầu `PRIORITY` với `passengerId` trống) | Nhánh `passengerId == null` ở `isEntitled` có hai hệ quả (tự chọn ra `STANDARD`, yêu cầu `PRIORITY` ra lỗi). Chỉ hệ quả thứ nhất có ca (T6) | Đã thêm T19, đạt |
| F3 | Minor | Xác nhận | `TicketPriceServiceImpl.java:76` | Q6 | Nhánh mã sản phẩm trống không có ca | Đã thêm T20 (null, rỗng, một dấu cách), đạt |
| F4 | Minor | Nghi ngờ | `TicketPriceServiceImpl.java:62` | Quy ước log | Mỗi lần tra giá ghi một dòng `tblSystemLog` bằng một giao dịch riêng. Nếu app gọi hàm này mỗi lần mở màn hình thì bảng log tăng nhanh. Xác nhận bằng đo khi bên bán vé gọi thật | Chấp nhận (giống `FareService`); xem lại khi có tải |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| G1 | Bản thật của `EntitlementService` đọc `tblPassengerEntitlement` | Ngoài phạm vi (Bảo) | Bảo cài theo hợp đồng ở Javadoc. Đến lúc đó không ai được giá ưu tiên | S | Có |
| G2 | Giá lúc hiển thị và giá lúc tạo đơn có thể khác nhau nếu giá đổi đúng ngày | srs-06 UP-SALE-02 chỉ nói "chốt lúc đặt" | Bên bán vé gọi lại `getTimePassPrice` trong chính giao dịch tạo đơn và lưu `ticketPriceId` | M | Có |
| G3 | Ưu tiên hết hạn giữa chừng sau khi đã mua vé tháng giá ưu tiên | 06 §6 mục 1 chốt giá lúc đặt, không nói vé còn dùng được bao lâu khi đối tượng hết hạn | Hỏi người duyệt: vé vẫn dùng đủ 30 ngày, hay bị thu hồi phần chênh | S | Có |
| G4 | Hàm tin `passengerId` do người gọi đưa vào | Chưa có endpoint | Khi có endpoint, lấy `passengerId` từ phiên đăng nhập, không từ tham số (tránh IDOR) | S | Có |
| G5 | Giá vé tháng metro một tháng theo QĐ 3553 (280.000 / 140.000) và vé dài hạn chưa nạp | UP-FARE-07, UP-FARE-05 | Nạp dữ liệu trong task riêng rồi dùng chính hàm này | M | Tùy |

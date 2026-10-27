# Tests: UNI-25

Status: `APPROVED` (auto-advance từ approve 1, 27/10/2026); kết quả bước 4: tất cả đạt (T1 đến T20, U1 đến U7)

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_fare_test` (dùng lại `FareScenarioSupport`), gọi thẳng `TicketPriceService`. Ca U là hàm thuần, không Spring. `DisplayName` bắt đầu bằng `UNI-25 T…` hoặc `UNI-25 U…`.
- Số tiền cố định lấy từ ticket và dữ liệu seed V18 (UNI-23): ngày 50.000, tuần 200.000, tháng 500.000 phổ thông, 250.000 ưu tiên. Giá dòng do test tự thêm là `999999`, ghi ngay ở cột Expected.
- "Bản giả" = `EntitlementService` đăng ký trong test, xác nhận cho khách `P1` chỉ vào ngày `D0 = 2026-10-27`. Khách `P2` không bao giờ được xác nhận.
- Không tính lại giá thành số mới. Ca "bằng 50%" so hai số đọc từ bảng, không tính giá trong mã.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | ticket, §1.4, UP-SALE-03, Q1 (c) | function | `MULTI_MONTH`, hạng yêu cầu `PRIORITY`, khách `P1`, ngày `D0` | `priceVnd = 250000`, `riderClass = PRIORITY`; `ticketPriceId` bằng id dòng `PRIORITY` của `MULTI_MONTH` trong `tblTicketPrice` |  Đạt |
| T2 | §1.2, UP-FARE-05 | function | `MULTI_MONTH`, hạng yêu cầu `STANDARD`, khách `P1`, ngày `D0` | `priceVnd = 500000`, `riderClass = STANDARD` (khách được xác nhận nhưng chọn giá thường) |  Đạt |
| T3 | ticket "bằng 50% giá thường", UP-SALE-03 | function | Tra `MULTI_MONTH` ở `PRIORITY` (khách `P1`) và ở `STANDARD`, cùng ngày `D0` | Giá thường gấp đôi giá ưu tiên: 500000 = 2 × 250000 |  Đạt |
| T4 | §1.4, Q1 (c) | function | `MULTI_MONTH`, hạng trống (tự chọn), khách `P1`, ngày `D0` | `riderClass = PRIORITY`, `priceVnd = 250000` |  Đạt |
| T5 | §1.4, 06 §6 mục 1 | function | `MULTI_MONTH`, hạng trống, khách `P2` (không được xác nhận), ngày `D0` | `riderClass = STANDARD`, `priceVnd = 500000` |  Đạt |
| T6 | D1 | function | `MULTI_MONTH`, hạng trống, `passengerId` trống, ngày `D0` | `riderClass = STANDARD`, `priceVnd = 500000` |  Đạt |
| T7 | §1.4, Q1 (c), Q6 | function | `MULTI_MONTH`, hạng yêu cầu `PRIORITY`, khách `P2`, ngày `D0` | Lỗi `PRIORITY_PRICE_NOT_ALLOWED` (422), không có giá |  Đạt |
| T8 | §1.3, §1.4, Q6 | function | `MULTI_DAY` và `MULTI_WEEK`, hạng yêu cầu `PRIORITY`, khách `P1`, ngày `D0` | Cả hai lỗi `PRIORITY_PRICE_NOT_ALLOWED` (04 §4.4: `AllowsPriorityPrice` chỉ vé tháng) |  Đạt |
| T9 | §1.3 | function | `MULTI_DAY` và `MULTI_WEEK`, hạng trống, khách `P1`, ngày `D0` | `STANDARD`, giá 50000 và 200000 |  Đạt |
| T10 | §1.2, UP-FARE-05 | function | `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH` ở `STANDARD`, ngày `D0` | 50000, 200000, 500000 |  Đạt |
| T11 | §1.5, Q2 (a) | function | Fixture: đóng dòng `PRIORITY` của `MULTI_MONTH` từ 2026-10-01. Hỏi `MULTI_MONTH`, hạng trống, khách `P1`, ngày `D0` | Lỗi `TICKET_PRICE_NOT_FOUND` (404). Không lùi về 500000 |  Đạt |
| T12 | §1.9, Q6 | function | `MULTI_MONTH`, hạng trống, khách `P1`, ngày 2025-06-26 (trước mọi dòng giá) | Lỗi `TICKET_PRICE_NOT_FOUND` (404) |  Đạt |
| T13 | §1.9, Q6, Q7 | function | (a) mã sản phẩm `NO_SUCH_PRODUCT`; (b) fixture: đặt `IsActive = false` cho `MULTI_WEEK` rồi hỏi `MULTI_WEEK` | Cả hai lỗi `TICKET_PRODUCT_NOT_FOUND` (404) |  Đạt |
| T14 | §1.2, UP-FARE-05 | function | Fixture: đóng dòng `STANDARD` của `MULTI_MONTH` từ 2026-12-01 và thêm dòng mới từ 2026-12-01 giá 999999. Hỏi 2026-11-30 và 2026-12-01 | 2026-11-30: 500000. 2026-12-01: 999999 (fixture) |  Đạt |
| T15 | Q7 | function | Fixture như T14 nhưng dòng mới từ 2026-10-28. Đồng hồ cố định `2026-10-27T17:30:00Z` (00:30 ngày 28/10 giờ Việt Nam). Hỏi `MULTI_MONTH`, `STANDARD`, ngày trống | 999999 (ngày Việt Nam 28/10, không phải ngày UTC 27/10) |  Đạt |
| T16 | §1.4, Q3 | function | Khách `P1` được xác nhận chỉ vào `D0`. Hỏi `MULTI_MONTH`, hạng trống, ngày `D0` và ngày `2026-10-28` | `D0`: `PRIORITY` 250000. 2026-10-28: `STANDARD` 500000 (ngày hỏi được chuyển sang `Entitlement`) |  Đạt |
| T17 | §1.8, Q4 (a) | function | Ngữ cảnh không có bản giả (bản mặc định của production). `MULTI_MONTH`, hạng trống, bất kỳ khách; rồi hạng yêu cầu `PRIORITY` | Hạng trống: `STANDARD` 500000. `PRIORITY`: lỗi `PRIORITY_PRICE_NOT_ALLOWED` |  Đạt |
| T18 | §1.1, §1.5, §1.6 | function | Đọc `server/src/main` | Không còn số 250000, 500000, 50000, 200000; không có phép nhân hay chia ra giá ưu tiên; không `double`, `float`, `BigDecimal` cho tiền (kiểm bằng review, không bằng test động) |  Đạt (review tĩnh: grep không còn số tiền cứng, không có phép tính giá ưu tiên) |
| T19 | D1, Q1 (c), Q6 | function | `MULTI_MONTH`, hạng yêu cầu `PRIORITY`, `passengerId` trống, ngày `D0` | Lỗi `PRIORITY_PRICE_NOT_ALLOWED` (422) | Đạt |
| T20 | Q6 | function | Mã sản phẩm `null`, rỗng `""` và một dấu cách `" "`, khách `P1`, ngày `D0` | Cả ba lỗi `TICKET_PRODUCT_NOT_FOUND` (404) | Đạt |

## Unit behaviors

Mọi hàng nằm trong `RiderClassSelectorTest`, hàm thuần, không Spring, không DB.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.4, Q1 (c) | Hạng trống, sản phẩm cho ưu tiên, khách được xác nhận | Chọn hạng | `PRIORITY` | Q1 (c): tự chọn | Quên cấp giá ưu tiên cho người được hưởng |
| U2 | §1.4, 06 §6 mục 1 | Hạng trống, sản phẩm cho ưu tiên, khách không được xác nhận | Chọn hạng | `STANDARD` | 06 §6 mục 1 | Cho giá ưu tiên khi chưa xác nhận |
| U3 | §1.3, §1.4 | Hạng trống, sản phẩm không cho ưu tiên, khách được xác nhận | Chọn hạng | `STANDARD` | 04 §4.4 | Cho giá ưu tiên với vé ngày hoặc tuần |
| U4 | Q1 (c) | Hạng yêu cầu `STANDARD`, sản phẩm cho ưu tiên, khách được xác nhận | Chọn hạng | `STANDARD` | Q1 (c): hạng rõ ràng được giữ | Tự nâng hạng khi người gọi đã chọn giá thường |
| U5 | §1.4, UP-SALE-03 | Hạng yêu cầu `PRIORITY`, sản phẩm cho ưu tiên, khách được xác nhận | Chọn hạng | `PRIORITY` | UP-SALE-03 | Từ chối nhầm người được hưởng |
| U6 | §1.4, Q1 (c), Q6 | Hạng yêu cầu `PRIORITY`, sản phẩm cho ưu tiên, khách không được xác nhận | Chọn hạng | Ném `PRIORITY_PRICE_NOT_ALLOWED`, không trả hạng nào | Q1 (c), Q6 | Tự chuyển sang `STANDARD` mà không báo |
| U7 | §1.3, §1.4, Q6 | Hạng yêu cầu `PRIORITY`, sản phẩm không cho ưu tiên, khách được xác nhận | Chọn hạng | Ném `PRIORITY_PRICE_NOT_ALLOWED` | 04 §4.4, Q6 | Cho giá ưu tiên với sản phẩm không cho phép |

## Unit-test run

| Lệnh | Kết quả | Ghi chú |
|---|---|---|
| Biên dịch: `cd server && sh ./mvnw -B -q -DskipTests test-compile` | Đạt (exit 0), 27/10/2026 | Chỉ biên dịch, chưa chạy test |
| Ba lớp của task: `scripts/unipass.sh test TicketPriceScenarioTest,TicketPriceDefaultEntitlementScenarioTest,RiderClassSelectorTest` (người dùng chạy 27/10/2026) | **Đạt: 30 test, 0 lỗi, `BUILD SUCCESS`** | 7 (U1 đến U7) + 21 (T1 đến T16 gồm các ca tham số) + 2 (T17) |
| Cả bộ test: `scripts/unipass.sh test` (người dùng chạy 27/10/2026) | **Đạt: 198 test, 0 lỗi, 0 fail, 0 bỏ qua, `BUILD SUCCESS`** | 168 test cũ (UNI-13, UNI-23, UNI-24) + 30 test mới |
| Chạy lại sau review (bỏ D3: `passengerId` vào log; thêm T19, T20): `scripts/unipass.sh test TicketPriceScenarioTest,TicketPriceDefaultEntitlementScenarioTest,RiderClassSelectorTest` rồi `scripts/unipass.sh test` | **Đạt: ba lớp 34 test, cả bộ 202 test, 0 lỗi, 0 fail, 0 bỏ qua, `BUILD SUCCESS`** (người dùng chạy 27/10/2026) | 34 = 30 + T19 + 3 ca của T20. 202 = 168 test cũ + 34. Đã gồm thay đổi log (bỏ D3) |

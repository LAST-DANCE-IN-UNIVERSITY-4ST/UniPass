# TEST: UNI-72

Command (scenario): `cd server && ./mvnw test -Dtest=WalletServiceTest,TicketOrderServiceTest,PassengerTicketControllerTest,WalletLedgerControllerTest,TicketDemoSeederTest`

Không có công thức tiền mới trong phạm vi này (tái dùng `createOrder`/`payOrder`/`topUp` đã có) — không ép thêm số khóa (8.595/18.625/4.000/216.585+83.415) vì chúng thuộc công thức cước/DTi, không liên quan tới seed vé hay nạp ví.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q8 | function | `POST /wallets/{id}/top-up` amount=50000 với cùng `Idempotency-Key` gửi 2 lần | Lần 2 trả lại đúng kết quả lần 1 (`replayed=true`), số dư chỉ tăng 50.000đ một lần, không phải 100.000đ | Chưa test | | |
| T2 | Q8 | function | Cùng `Idempotency-Key` ở T1, lần 3 gửi với amount=100000 (khác) | 409 `IDEMPOTENCY_CONFLICT` | Chưa test | | |
| T3 | Q8 | function | `Idempotency-Key` rỗng hoặc > 80 ký tự | 400 `IDEMPOTENCY_KEY_INVALID` | Chưa test | | |
| T4 | Q1, Q3 | function | Sau khi `TicketDemoSeeder` chạy, gọi `GET /passenger-tickets/mine?page=0&size=20` cho pax02 | `totalElements=20`, đúng 14 `MULTI_DAY` + 4 `MULTI_WEEK` + 2 `MULTI_MONTH`, mới nhất trước | Chưa test | | |
| T5 | Q7 | function | `GET /wallets/{pax02}/ledger?page=0&size=10` sau seed (1 TOPUP + 20 TICKET_PURCHASE = 21 dòng cộng dòng gốc UNI-26) | `totalElements` khớp số dòng thật trong DB, `items` sắp theo `postedAt` giảm dần | Chưa test | | |
| T6 | Q7 | function | `GET /wallets/{pax02}/ledger?from=<sau khi seed xong>&to=<now>` | Chỉ trả các dòng `TOPUP`/`TICKET_PURCHASE` do UNI-72 tạo, không lẫn dòng 100.000đ gốc UNI-26 (nạp trước đó) | Chưa test | | |
| T7 | Q3, Q4 | function | Chạy `TicketDemoSeeder` 2 lần liên tiếp | Lần 2 không tạo thêm dòng nào (idempotent), vẫn đúng 20 `tblPassengerTicket` cho pax02 | Chưa test | | |
| T8 | Q3 | function | Sau seed, số dư ví pax02 | 100.000 (gốc UNI-26) + 3.000.000 (top-up UNI-72) − 2.500.000 (20 vé) = 600.000đ | Chưa test | | |
| T9 | Q5 (thu hẹp) | function | `TicketDemoSeeder` không đụng bảng nào ngoài `tblPayment`, `tblLedgerEntry`, `tblAccountBalance`, `tblTicketOrder(Line)`, `tblPassengerTicket`, `tblIdempotencyKey` | Không có thay đổi ở `tblRoute`, `tblStop`, `tblPassengerEntitlement`, `tblSettlementRun` v.v. | Chưa test | | |

## Unit behaviors

| Id | Behavior | Oracle | Bug if missing | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|
| U1 | `LedgerEntryMapper.toResponse` map đủ 7 trường, không lộ `rideId`/`ticketOrderId`/`paymentId`/`reversalOf*` | So với `LedgerEntryRecord` input, các trường nguồn kỹ thuật không xuất hiện trong `LedgerEntryResponse` | Lộ khóa nội bộ ra API khách hàng | Chưa test | | |
| U2 | Fingerprint của `topUp` idempotency phân biệt theo `(transitAccountId, amountVnd)` | Cùng tài khoản, amount khác nhau, cùng key → fingerprint khác nhau | Hai lần nạp khác số tiền bị coi là cùng 1 yêu cầu, trả nhầm kết quả cũ | Chưa test | | |

## Screens (Vitest/Playwright, Q9–Q11)

| Id | Spec | Kind | Expected | Result |
|---|---|---|---|---|
| S1 | Q2 | screen | `OrderSummary` hiển thị tên sản phẩm đã dịch (`productLabel`), không còn mã thô `MULTI_MONTH` | Chưa test |
| S2 | Q9, Q10 | screen | 4 màn `tickets`, `card`, `recommendations`, `wallet` dùng đúng token màu/spacing trong `src/styles/tokens.css` (không có `#hex`/`bg-green-600` ngoài 2 file khóa) — kiểm bằng `check-design-tokens.mjs` | Chưa test |
| S3 | Q7 | screen | `wallet` hiển thị số dư, form nạp tiền, danh sách lịch sử giao dịch có phân trang + bộ lọc ngày | Chưa test |
| S4 | Q1 | screen | `tickets` có khu vực/tab xem lại vé đã mua (`MyTicketsList`) sau khi mua | Chưa test |

Ghi chú: cột Result giữ `Chưa test` cho tới khi bước 4 (`unipass-verify`) chạy thật và điền qua `scripts/test-report.mjs`. Không tự sửa cột này.

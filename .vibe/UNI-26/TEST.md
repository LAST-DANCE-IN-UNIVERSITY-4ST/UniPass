# Tests: UNI-26

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026); kết quả bước 4: tất cả đạt (T1 đến T33, U1 đến U6), 28/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_wallet_test`. Ca T1 đến T18 và T31 đi qua HTTP (T7 và T8 mở thêm kết nối riêng tới database) (`/api/v1/wallets/...`) với phiên đăng nhập của hành khách; ca T19 đến T30 gọi `LedgerService` trực tiếp. Ca U là hàm thuần, không Spring. `DisplayName` bắt đầu bằng `UNI-26 T…` hoặc `UNI-26 U…`.
- Mỗi ca dùng hành khách, ví và id ngẫu nhiên của riêng nó; sổ chỉ ghi thêm nên không dọn giữa các ca. Mọi phép đếm và so sánh chỉ trên ví của ca đó.
- Số tiền là số đầu vào do test đặt. Số cần so là cộng trừ đơn giản của chính các số đó, ghi sẵn ở cột Expected. Không có công thức cước, không có số cố định của dự án.
- "Ví A" = ví `ACTIVE` của hành khách A, hạn mức 0, chưa có dòng số dư, trừ khi ca nói khác. "Hành khách B" = người dùng khác, không sở hữu ví A.
- Dòng sổ đọc bằng kết nối chủ sở hữu (`admin()`), vì vai trò ứng dụng cũng đọc được nhưng test cần xem cả khi ứng dụng lỗi.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.1, 1.2, Q10 | function | A đăng nhập, `POST top-up` `{amountVnd: 100000}` vào ví A (chưa có dòng số dư) | 200. `balanceVnd = 100000`, `ledgerEntryId` có giá trị. Đúng một dòng sổ của ví A: `EntryType = TOPUP`, `Direction = CR`, `AmountVnd = 100000`, `BalanceAfterVnd = 100000`, `PaymentId` khác trống, `LedgerEntryId` bằng `ledgerEntryId` trả về. `tblAccountBalance`: `BalanceVnd = 100000`, `LastLedgerEntryId` bằng id dòng sổ, `RowVersion` lớn hơn trước lần nạp | Đạt |
| T2 | 1.3, Q1 (a), Q8 (a) | function | Như T1 với `idempotencyKey = "abc-123"`; rồi một ví khác nạp không có khóa | `tblPayment` của lần nạp có khóa: `Purpose = WALLET_TOPUP`, `Method = PAYMENT_GATEWAY`, `Direction = IN`, `Status = SUCCEEDED`, `AmountVnd = 100000`, `TransitAccountId` = ví A, `PaidAt` = giờ đồng hồ test, `CreatedBy = UpdatedBy` = id người dùng A, `ProviderCode` trống, `ProviderTxnId = "abc-123"`, `LedgerEntryId` và `LedgerBusinessDate` bằng của dòng sổ. Lần nạp không khóa: `ProviderTxnId` trống | Đạt |
| T3 | 1.2 | function | Ví A nạp lần lượt 50000, 30000, 20000 | Ba dòng sổ có `BalanceAfterVnd` = 50000, 80000, 100000 theo thứ tự `LedgerEntryId`. `balanceVnd = 100000`. `checkBalance` khớp: `ledgerSumVnd = 100000`, `matches = true`, `differenceVnd = 0` | Đạt |
| T4 | 1.2 | function | Ví A nạp 4 lần đồng thời (4 luồng), mỗi lần 1000 | 4 phản hồi 200. 4 dòng sổ có `BalanceAfterVnd` = 1000, 2000, 3000, 4000 theo thứ tự. `balanceVnd = 4000`. `checkBalance` khớp (không mất lần nạp nào). Chỉ 4 luồng vì mỗi yêu cầu giữ 2 kết nối (một cho transaction, một cho nhật ký `tblSystemLog` ở transaction riêng) và pool mặc định có 10 | Đạt |
| T5 | 1.4 | function | Ví A nạp lần lượt: `amountVnd` = 0; −1000; thiếu trường; `100.5`; `100.0`; `"abc"` | Cả sáu: 400. Không dòng sổ, không dòng `tblPayment`, không dòng số dư của ví A | Đạt |
| T6 | 1.4, D2 | function | Fixture: ví A có `BalanceVnd = 9223372036854775757` (= giới hạn `long` trừ 50). Nạp `{amountVnd: 100}` | 400 `INVALID_MONEY_AMOUNT`. Số dư vẫn `9223372036854775757`. Không dòng sổ, không `tblPayment` mới | Đạt |
| T7 | 1.1 | function | Fixture: trigger của chủ sở hữu làm mọi `INSERT` vào `tblLedgerEntry` báo lỗi. Ví A nạp 100000 | Phản hồi 5xx. Không dòng `tblPayment`, `BalanceVnd` vẫn 0 (hoặc chưa có dòng số dư), không dòng sổ. (Cả hai bị hủy khi một bước hỏng.) Trigger bị gỡ sau ca | Đạt |
| T8 | 1.5 | function | Có một dòng sổ `TOPUP` của ví A. (a) Kết nối vai trò `unipass_app` chạy `UPDATE tblLedgerEntry set AmountVnd = 1` và `DELETE FROM tblLedgerEntry`. (b) Kết nối chủ sở hữu chạy cùng hai câu | (a) Cả hai bị từ chối (thiếu quyền). (b) Cả hai bị từ chối (trigger `tblledgerentry is append-only`). Dòng sổ vẫn nguyên: `AmountVnd = 100000` | Đạt |
| T9 | 1.7, Q2 (a) | function | B đăng nhập, nạp 100000 vào ví A | 403 `UNAUTHORIZED`. Không dòng sổ, không `tblPayment`, số dư ví A không đổi | Đạt |
| T10 | 1.7, Q10 | function | Ví A có số dư 100000 (qua T1). A gọi `GET balance`; B gọi `GET balance` của ví A | A: 200, `balanceVnd = 100000`, `ledgerEntryId` trống. B: 403 `UNAUTHORIZED` | Đạt |
| T11 | Q7 (a), D1 | function | A đăng nhập, nạp và xem số dư với một `transitAccountId` không có | Cả hai: 404 `WALLET_NOT_FOUND`. Không `tblPayment`, không dòng sổ, không dòng số dư | Đạt |
| T12 | Q7 (a) | function | Chủ ví `SUSPENDED` và chủ ví `CLOSED` nạp 100000 vào ví của mình | Cả hai: 422 `WALLET_NOT_ACTIVE`. Không `tblPayment`, không dòng sổ | Đạt |
| T13 | Q7 (a) | function | Ví A `ACTIVE` chưa có dòng `tblAccountBalance`. Nạp 100000 | 200. Dòng `tblAccountBalance` được tạo: `BalanceVnd = 100000`, `OverdraftLimitVnd = 0` | Đạt |
| T14 | 1.7, UP-IAM-14 | function | Không đăng nhập, nạp và xem số dư ví A | Cả hai: 401. Không ghi gì | Đạt |
| T15 | 1.9, Q8 (a) | function | Ví A nạp hai lần, cùng `idempotencyKey = "same-key"`, mỗi lần 10000 | Cả hai 200 (khóa chưa chặn trùng). Hai dòng sổ, `balanceVnd = 20000`. Cả hai `tblPayment` có `ProviderTxnId = "same-key"` và `ProviderCode` trống | Đạt |
| T16 | Q8, D8 | function | Ví A nạp với `idempotencyKey` 81 ký tự; rồi 80 ký tự | 81 ký tự: 400, không ghi gì. 80 ký tự: 200 | Đạt |
| T17 | Q9 | function | Đồng hồ `2026-10-27T17:30:00Z`; ví A nạp 100000. Rồi đồng hồ `2026-10-27T16:59:00Z`; nạp 100000 | Lần 1: `PostedAt = 2026-10-27T17:30:00Z`, `BusinessDate = 2026-10-28`. Lần 2: `BusinessDate = 2026-10-27` | Đạt |
| T18 | Q9 | function | Ví A nạp 1 rồi 5000000000 | Cả hai 200. `balanceVnd = 5000000001`. Không có giới hạn tối thiểu hay tối đa | Đạt |
| T19 | Q5 (a), 1.6, 1.8 | function | `LedgerService.post` lần lượt trên ví A: `TOPUP` `CR` 100000 (nguồn `PaymentId`); `FARE_HOLD` `DR` 12000 (nguồn `RideId`); `FARE_RELEASE` `CR` 4200 (nguồn `RideId`) | `BalanceAfterVnd` = 100000, 88000, 92200. `balanceVnd = 92200`. `checkBalance`: `ledgerSumVnd = 92200`, `matches = true` | Đạt |
| T20 | Q5 (a), 05 §4.2 | function | Ví A có hạn mức 5000 và số dư 3000 (fixture có dòng sổ khớp). `post DR` 8000; rồi `post DR` 1; | `DR 8000`: thành công, `BalanceAfterVnd = -5000` (đúng sàn, `BalanceVnd >= -OverdraftLimitVnd`). `DR 1` tiếp theo: `INSUFFICIENT_BALANCE`, không dòng sổ mới, số dư vẫn `-5000` | Đạt |
| T21 | 1.4a, Q3 (a), Q4 (3) | function | Ví A: `TOPUP` 100000 có `PaymentId = P`, được đảo bằng `reverseEntry(id, "khiếu nại")` | Một dòng mới: `EntryType = REVERSAL`, `Direction = DR`, `AmountVnd = 100000`, `ReversalOfLedgerEntryId` = id dòng gốc, `ReversalOfBusinessDate` = ngày của dòng gốc, `PaymentId = P`, `BalanceAfterVnd = 0`. `balanceVnd = 0`. Dòng gốc không đổi (vẫn `CR`, 100000). `checkBalance` khớp | Đạt |
| T22 | 1.4a, Q4 (1) | function | Ví A: `post FARE_HOLD DR 12000` (nguồn `RideId`) rồi `reverseEntry` dòng đó | Dòng đảo `Direction = CR`, `AmountVnd = 12000`, nguồn là cùng `RideId` của dòng gốc. Số dư về giá trị trước khi giữ. `checkBalance` khớp | Đạt |
| T23 | Q4 (2), D3 | function | `reverseEntry` cùng một dòng hai lần | Lần 1 thành công. Lần 2: `LEDGER_ENTRY_ALREADY_REVERSED` (409). Đúng một dòng `REVERSAL` cho dòng gốc | Đạt |
| T24 | Q4 (1), D3 | function | `reverseEntry` một dòng `REVERSAL` | `LEDGER_ENTRY_NOT_REVERSIBLE` (422). Không dòng mới | Đạt |
| T25 | Q4 (4) | function | Ví A (hạn mức 0): nạp 100000, rồi `post FARE_HOLD DR 100000` (số dư 0), rồi `reverseEntry` dòng nạp | `INSUFFICIENT_BALANCE` (422). Không dòng `REVERSAL`, số dư vẫn 0. Dòng nạp chưa bị đảo (đảo lại sau khi có `CR` bù thì được) | Đạt |
| T26 | Q4, D3 | function | `reverseEntry` với id không có dòng sổ nào | `LEDGER_ENTRY_NOT_FOUND` (404) | Đạt |
| T27 | Q4 (2), Q4 (5) | function | Hai luồng cùng `reverseEntry` một dòng nạp 100000 | Đúng một luồng thành công, luồng kia nhận `LEDGER_ENTRY_ALREADY_REVERSED`. Một dòng `REVERSAL`. Số dư 0. Sau lần đảo thành công, `tblSystemLog` có một dòng `INFO` chứa id dòng gốc và chuỗi lý do | Đạt |
| T28 | 1.6, Q6 (a) | function | (a) Ví chưa có dòng số dư và chưa có dòng sổ. (b) Fixture: ví có `BalanceVnd = 50000` mà không có dòng sổ. (c) Ví nạp 100000, rồi chủ sở hữu sửa `BalanceVnd` lên 100007 | (a) `matches = true`, `balanceVnd = 0`, `ledgerSumVnd = 0`, `differenceVnd = 0`. (b) `matches = false`, `ledgerSumVnd = 0`, `differenceVnd = 50000`. (c) `matches = false`, `ledgerSumVnd = 100000`, `differenceVnd = 7`. Mỗi ca lệch (b, c) thêm đúng một dòng `ERROR` vào `tblSystemLog`; ca khớp thì không thêm | Đạt |
| T29 | 1.8, V09 | function | `post` với `TOPUP` `CR` có nguồn `RideId` rồi nguồn `PaymentId`; `post` với số tiền 0 và âm; `post` kiểu `REVERSAL` | Số tiền 0, âm và kiểu `REVERSAL`: bị từ chối (`IllegalArgumentException`), không dòng sổ. Hai lệnh đầu thành công (nguồn khác nhau đều hợp lệ) | Đạt |
| T30 | 1.10, Q7 | function | Ứng dụng khởi động với seeder bật; sau đó gọi lại `run()` của seeder | Có `PAX-01`, `PAX-02`, `PAX-03` với UUID cố định của PLAN §3. `PAX-01`: ví `ACTIVE`, số dư 0. `PAX-02`: ví `ACTIVE`, số dư 100000, một `tblPayment` và một dòng sổ `TOPUP` 100000, `checkBalance` khớp. `PAX-03`: ví `SUSPENDED`. Gọi lại seeder: số dòng của mỗi bảng không đổi | Đạt |
| T31 | 1.10, 1.7, Q7 | function | Đăng nhập `pax01`, `pax02`, `pax03` bằng mật khẩu seed. `pax01` xem số dư ví của mình; `pax02` xem số dư ví của mình; `pax01` nạp vào ví PAX-02; `pax03` nạp vào ví của mình | `pax01` xem ví mình: 200, `balanceVnd = 0`. `pax02` xem ví mình: 200, `balanceVnd = 100000`. `pax01` nạp vào ví PAX-02: 403. `pax03`: 422 `WALLET_NOT_ACTIVE`. Ca không ghi gì vào ví seed, để T30 không phụ thuộc thứ tự chạy | Đạt |
| T33 | 1.7, D6 | function | Hành khách A là chủ ví `ACTIVE` (có dòng số dư 0) nhưng không có vai trò `PASSENGER` (thiếu `WALLET:TOPUP`). A đăng nhập, nạp 100000, rồi xem số dư | Nạp: 403 `UNAUTHORIZED`, không `tblPayment`, không dòng sổ, số dư vẫn 0. Xem số dư: 200, `balanceVnd = 0` (chỉ kiểm chủ) | Đạt |
| T32 | 1.5 | function | Đọc `server/src/main` | Không có `update tblLedgerEntry`, `delete from tblLedgerEntry` hay `truncate` trên sổ; `LedgerEntryJdbcRepository` chỉ có `insert`, `findById`, `existsReversalOf`, `sumSignedByAccount` (kiểm bằng review/grep, không bằng test động) | Đạt (grep `server/src/main/java`: không có `update tblLedgerEntry`, `delete from tblLedgerEntry`, `truncate`) |

## Unit behaviors

Mọi hàng nằm trong `LedgerDomainTest`, hàm thuần, không Spring, không DB.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.1, 1.4a, 05 §4.5 | Hướng `CR` và hướng `DR` | Lấy dấu và hướng ngược | `CR`: +1, ngược lại `DR`. `DR`: −1, ngược lại `CR` | 05 §4.5: "CR (cộng vào ví), DR (trừ khỏi ví)" | Đảo dấu: nạp tiền làm số dư giảm; dòng đảo cùng hướng với dòng gốc |
| U2 | Q4 (1) | Từng loại trong 9 loại bút toán | Hỏi có đảo được không | `REVERSAL`: không. 8 loại còn lại: có | Q4 (1): "mọi loại trừ chính REVERSAL" | Cho đảo dòng đảo (vòng lặp), hoặc chặn nhầm loại khác |
| U3 | 1.3, V09 | Hai nguồn cùng lúc (`PaymentId` và `RideId`); nguồn chuyến đi không có ngày | Dựng `LedgerSource` | Mỗi lần bị từ chối (`IllegalArgumentException`). Một nguồn hợp lệ dựng được và giữ đúng giá trị | V09 `CK_tblLedgerEntry_Source` (đúng một nguồn) | Lỗi vi phạm ràng buộc DB mới lộ ở lúc ghi, thành 500 |
| U4 | Q6 (a) | Số dư 100000 và tổng sổ 100000; 100007 và 100000; 0 và 0; 0 và 100000 | Dựng `BalanceCheckResult` | Khớp, lệch 7, khớp, lệch −100000 (`differenceVnd = balanceVnd − ledgerSumVnd`) | Q6 (a) và D4 | Báo khớp khi lệch; đảo dấu chênh lệch |
| U5 | Q9, UNI-24 D5 | Instant `2026-10-27T16:59:59.999Z`, `2026-10-27T17:00:00Z`, `2026-10-28T00:00:00Z` | Lấy ngày nghiệp vụ | `2026-10-27`, `2026-10-28`, `2026-10-28` | Q9: ngày theo `Asia/Ho_Chi_Minh` của `PostedAt` (UTC+7, nửa đêm Việt Nam = 17:00 UTC) | Dùng ngày UTC; sai lệch 7 giờ quanh nửa đêm |
| U6 | 1.4 | Số dư `Long.MAX_VALUE` và tổng sổ −1 | Dựng `BalanceCheckResult` | Ném lỗi số học, không trả chênh lệch sai | 1.4: kiểm tràn số | Chênh lệch tràn thành số âm rồi báo khớp sai |

## Unit-test run

| Lệnh | Ngày | Kết quả |
|---|---|---|
| `scripts/unipass.sh test WalletTopUpScenarioTest,LedgerScenarioTest,LedgerAppendOnlyScenarioTest,WalletDemoSeedScenarioTest,LedgerDomainTest` | 28/10/2026 | Lần 1: 60 test, 1 lỗi: `LedgerAppendOnlyScenarioTest.t8a` (xem Fix log) |
| `scripts/unipass.sh test` (cả bộ) | 28/10/2026 | 262 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS`. 60 test của UNI-26 (22 `LedgerDomainTest`, 22 `WalletTopUpScenarioTest`, 11 `LedgerScenarioTest`, 3 `LedgerAppendOnlyScenarioTest`, 2 `WalletDemoSeedScenarioTest`) |
| `scripts/unipass.sh test` (cả bộ, sau khi thêm D6 và T33) | 28/10/2026 | 263 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS`. 61 test của UNI-26 (thêm T33) |
| `scripts/unipass.sh docs` | 28/10/2026 | `export=ok`, `check=ok`; `docs/api/thu.md` và `docs/api/openapi.json` đổi đúng phần ví |

## Fix log

| Vòng | Ca | Lỗi | Sửa |
|---|---|---|---|
| 1 | T8a | Test kiểm chữ "permission denied" ở thông điệp ngoài của Spring (`bad SQL grammar`); cơ sở dữ liệu đã từ chối đúng, lý do nằm ở nguyên nhân gốc | Sửa vị trí kiểm trong test thành `rootCause()`. Giá trị mong đợi (bị từ chối) không đổi; mã không đổi |

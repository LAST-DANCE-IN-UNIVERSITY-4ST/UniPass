# Tests: UNI-27

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026); kết quả bước 4: tất cả đạt (T1 đến T18, U1 đến U8), 28/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_wallet_test` (dùng lại `WalletScenarioSupport`), gọi thẳng `RideWalletService` (không HTTP, không đăng nhập: bên gọi là hệ thống của Bảo, Q9). Ca U là hàm thuần, không Spring. `DisplayName` bắt đầu bằng `UNI-27 T…` hoặc `UNI-27 U…`.
- Bản giả `NetworkQuery` (Q1, Q2): **bus A** gồm ga 1 = 0 m, ga 2 = 6.000 m, ga 3 = 15.000 m (cuối tuyến); **bus B** gồm ga 1 = 0 m, ga 2 = 6.000 m (cuối tuyến); **metro** gồm ga 1 = 0 m, ga 2 = 700 m, ga 12 = 12.500 m (cuối tuyến).
- Số cước: buýt điện tử 3.000 + 450/km, metro điện tử 8.000 + 850/km (CLAUDE.md). Mọi số tiền ở cột Expected là hằng ghi sẵn: buýt 6 km = 5.700 (srs-05 §4: 3.000 + 450×6); metro 700 m = 8.595 và 12.500 m = 18.625 (UNI-24 T1, T2). **Bus A, hold từ ga 1 (15.000 m) = 9.750** và **bus A, hold từ ga 2 (9.000 m) = 7.050** theo Q2 (người dùng chốt 15.000 m) và công thức đã khóa 3.000 + 450/km; release tại ga 2 từ ga 1 = 9.750 − 5.700 = 4.050. Bus B hold từ ga 1 (6.000 m) = 5.700.
- "Ví A" = ví `ACTIVE` hạn mức 0 của một hành khách mới, nạp sẵn qua sổ (`topUpThroughLedger`) số tiền ghi ở từng ca. Mỗi ca dùng ví, chuyến và id ngẫu nhiên của riêng nó (sổ chỉ ghi thêm nên không dọn).
- Chuyến có `rideId` riêng của từng ca và `rideBusinessDate = 2026-10-28`. `onDate = 2026-10-28`.
- Bản mặc định của production không có bản giả: kiểm ở U8.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.1, 1.2, 1.6, Q2 | function | Ví A nạp 100000. `holdFare` bus A, ga 1 | Một dòng `FARE_HOLD`, `DR`, `AmountVnd = 9750`, `BalanceAfterVnd = 90250`, `RideId` và `RideBusinessDate` của chuyến. Kết quả: `heldAmountVnd = 9750`, `balanceVnd = 90250`, `replayed = false`, `fareRuleId` bằng id dòng `BUS_ELECTRONIC_2025`. `tblAccountBalance = 90250`. Gọi không có người đăng nhập vẫn chạy (Q9) | Đạt |
| T2 | 1.1, UP-WAL-05, Q3 (a) | function | Ví A có số dư 9749 rồi 9750 (hai ví): `holdFare` bus A, ga 1 | Số dư 9749: `INSUFFICIENT_BALANCE`, không dòng sổ, số dư vẫn 9749. Số dư 9750: thành công, `BalanceAfterVnd = 0` (đủ đúng bằng hold thì được) | Đạt |
| T3 | 1.1, Q3 (a), 05 §4.2 | function | Ví A có số dư 5000 và `OverdraftLimitVnd = 5000` (chủ sở hữu sửa). `holdFare` bus A, ga 1 (9750) | `INSUFFICIENT_BALANCE`, không dòng sổ: hạn mức âm không dùng để giữ cước. Số dư vẫn 5000 | Đạt |
| T4 | 1.3, UP-WAL-06, srs-05 §4 | function | Ví A nạp 100000, `holdFare` bus A ga 1 (hold 9750), rồi `releaseFare` xuống ga 2 (6.000 m) | Một dòng `FARE_RELEASE`, `CR`, `AmountVnd = 4050` (= 9750 − 5700), `BalanceAfterVnd = 94300`, cùng `RideId` với hold. Kết quả: `releasedAmountVnd = 4050`, `replayed = false`. `checkBalance` khớp (`ledgerSumVnd = 94300`) | Đạt |
| T5 | 1.4, UP-WAL-06, 07 B.5 | function | Ví A nạp 100000, `holdFare` bus A ga 1, **không gọi release** | Không có dòng `FARE_RELEASE`. Số dư vẫn 90250 (hold giữ nguyên là cước cuối). `checkBalance` khớp (`ledgerSumVnd = 90250`) | Đạt |
| T6 | 1.3, 07 B.5 | function | Ví A nạp 100000, `holdFare` bus B ga 1 (hold 5700), `releaseFare` xuống ga 2 (6.000 m, đúng cuối tuyến) | `releasedAmountVnd = 0`, `ledgerEntryId` trống, không có dòng `FARE_RELEASE`. Số dư vẫn 94300 (= 100000 − 5700) | Đạt |
| T7 | Q6 (3), (4) | function | (a) `releaseFare` cho một chuyến chưa có hold. (b) Ví A: hold bus A ga 1, `reverseEntry` dòng hold, rồi `releaseFare` | Cả hai: `FARE_HOLD_NOT_FOUND` (404), không dòng sổ mới. Số dư ở (b) về lại 100000 sau khi đảo và không đổi sau release | Đạt |
| T8 | Q6 (2) | function | Ví A nạp 100000, `holdFare` bus A **ga 2** (hold 7050), rồi `releaseFare` đi ga 1 xuống ga 3 (cước thực 9750) | `FARE_EXCEEDS_HOLD` (422), không dòng `FARE_RELEASE`, số dư vẫn 92950 | Đạt |
| T9 | Q6, UP-FARE-06 | function | Ví A nạp 100000, `holdFare` bus A ga 1 ngày 2026-10-28 (rule `R_old` = `BUS_ELECTRONIC_2025`, hold 9750). Fixture: đóng `R_old` từ 2026-10-29 và thêm dòng mới từ 2026-10-29 (base 3500, 500/km). `releaseFare` xuống ga 2 với `fareRuleId = R_old`. Rồi `holdFare` bus A ga 1 cho chuyến khác với `onDate = 2026-10-29` | Release = 4050 (như T4: dùng dòng giá cũ theo id, không bị dòng mới làm đổi). Hold ngày 2026-10-29 = 11000 (fixture: 3500 + 500×15) với `fareRuleId` của dòng mới. Fixture được dọn sau ca | Đạt |
| T10 | 1.7, Q5 (a), D5 | function | Ví A nạp 100000. `holdFare` bus A ga 1 hai lần cùng chuyến; rồi cùng chuyến nhưng ga 2 (hold 7050); rồi cùng chuyến nhưng ví khác | Lần 2: `replayed = true`, cùng `ledgerEntryId`, một dòng duy nhất, số dư 90250 (không giữ hai lần). Ga 2: `IDEMPOTENCY_CONFLICT` (409), không dòng mới. Ví khác: `IDEMPOTENCY_CONFLICT`, không dòng mới | Đạt |
| T11 | 1.7, Q5 | function | Ví A nạp 100000. Bốn luồng cùng gọi `holdFare` bus A ga 1 cho cùng một chuyến | Đúng một dòng `FARE_HOLD`. Cả bốn trả cùng `ledgerEntryId`, đúng ba kết quả `replayed = true`. Số dư 90250. `checkBalance` khớp | Đạt |
| T12 | 1.7, Q5 | function | Ví A nạp 100000, hold bus A ga 1. `releaseFare` xuống ga 2 hai lần; rồi lần thứ ba xuống ga 3 (cước thực 9750, release 0) cho cùng chuyến | Lần 2: `replayed = true`, cùng dòng, một dòng `FARE_RELEASE` 4050, số dư 94300. Lần 3: `IDEMPOTENCY_CONFLICT` (409: đã có release 4050, lần này tính ra 0), không dòng mới | Đạt |
| T13 | 1.5, UP-WAL-07, Q8, srs-05 UP-WAL-07 | function | Ví A nạp 100000 rồi `chargeFare` metro ga 1 → ga 2; ví B nạp 100000 rồi `chargeFare` metro ga 1 → ga 12 | Ví A: một dòng `FARE_CHARGE`, `DR`, `AmountVnd = 8595`, `BalanceAfterVnd = 91405`, `fareRuleId` của dòng `METRO_ELECTRONIC_2025`. Ví B: `AmountVnd = 18625`, `BalanceAfterVnd = 81375`. Nguồn là chuyến đi | Đạt |
| T14 | 1.5, Q3 (a) | function | Ví A có số dư 8594, ví B có số dư 8595. `chargeFare` metro ga 1 → ga 2 | Ví A: `INSUFFICIENT_BALANCE`, không dòng sổ. Ví B: thành công, `BalanceAfterVnd = 0` | Đạt |
| T15 | 1.5, 1.7, Q5 | function | Ví A nạp 100000. `chargeFare` metro ga 1 → ga 2 hai lần cùng chuyến; rồi cùng chuyến nhưng ga 1 → ga 12 | Lần 2: `replayed = true`, một dòng `FARE_CHARGE` 8595, số dư 91405. Ga 12: `IDEMPOTENCY_CONFLICT`, không dòng mới | Đạt |
| T16 | Q9, Q7 (UNI-26) | function | (a) `holdFare` và `chargeFare` cho `transitAccountId` không có. (b) Cho ví `SUSPENDED` (có 100000). (c) Ví `ACTIVE` chưa có dòng số dư nào. (d) Ví `ACTIVE` nạp 100000, hold, rồi chủ sở hữu đổi ví thành `SUSPENDED`, rồi `releaseFare` | (a) `WALLET_NOT_FOUND` (404). (b) `WALLET_NOT_ACTIVE` (422), không dòng sổ. (c) `INSUFFICIENT_BALANCE` (số dư 0 < hold). (d) Release thành công 4050 dù ví đã bị khóa | Đạt |
| T17 | srs-05 §3.2, 1.6 | function | Ví A: nạp 100000; hold bus A ga 1 (9750); release xuống ga 2 (4050); charge metro ga 1 → ga 2 (8595) | `BalanceAfterVnd` lần lượt 100000, 90250, 94300, 85705. `balanceVnd = 85705`. `checkBalance`: `ledgerSumVnd = 85705`, `matches = true` | Đạt |
| T18 | 1.2, 1.6 | function | Đọc `server/src/main` | `RideWalletServiceImpl` và mọi file mới không chứa số 3000, 450, 8000, 850 hay phép nhân/chia ra cước; mọi dòng sổ đi qua `LedgerService.post`; không có `double`, `float`, `BigDecimal` cho tiền (kiểm bằng review/grep, không bằng test động) | Đạt (grep `RideWalletServiceImpl`, `RideFareCalculator`, các record và giao diện mới: không có 3000, 450, 8000, 850; không có `double`, `float`, `BigDecimal`; `RideWalletServiceImpl` không gọi `insert`, `credit`, `debit` trực tiếp) |

## Unit behaviors

Hàng U1 đến U7 nằm trong `RideFareCalculatorTest` (hàm thuần, không Spring, không DB). U8 nằm trong `NotConnectedNetworkQueryTest`.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.3, srs-05 §4 | Hold 9750, cước thực 5700 (buýt 6 km) | Tính phần hoàn | 4050 | srs-05 §4: release = hold − (3.000 + 450×6) | Hoàn sai số; trừ ngược dấu |
| U2 | 1.3, 07 B.5 | Hold 5700, cước thực 5700 | Tính phần hoàn | 0 | 07 B.5: ghi `FARE_RELEASE` chỉ khi release > 0 | Ghi dòng hoàn 0 đồng (CK `AmountVnd > 0` sẽ nổ) |
| U3 | Q6 (2) | Hold 7050, cước thực 9750 | Tính phần hoàn | Ném `FARE_EXCEEDS_HOLD`, không trả số âm | Q6 (2) | Hoàn số âm thành trừ thêm tiền khách |
| U4 | Q3 (a) | Số dư 9750, số tiền 9750 | Kiểm đủ tiền | Không ném lỗi (đủ đúng bằng là được) | Q3 (a): "số dư ≥ số tiền" | Dùng `>` thay `>=`, từ chối đúng ngưỡng |
| U5 | Q3 (a), UP-WAL-05 | Số dư 9749, số tiền 9750 | Kiểm đủ tiền | Ném `INSUFFICIENT_BALANCE` | UP-WAL-05: số dư nhỏ hơn thì từ chối | Cho giữ cước khi thiếu 1 đồng |
| U6 | Q3 (a), 05 §4.2 | Số dư 5000, số tiền 9750 (hạn mức âm 5000 không được tính vì không có tham số này) | Kiểm đủ tiền | Ném `INSUFFICIENT_BALANCE` | Q3 (a) | Cộng hạn mức âm vào ngưỡng |
| U7 | Q5 (a) | Số tiền đã ghi 4050 và số tiền mới 4050; rồi 4050 và 0 | So sánh khi gọi lại | Giống nhau: không lỗi. Khác nhau: `IDEMPOTENCY_CONFLICT` | Q5 (a) | Chấp nhận lời gọi lại với số tiền khác như thể trùng |
| U8 | D1, Q1 | Bản mặc định `NotConnectedNetworkQuery` | Gọi `distanceMetres` và `distanceToTerminalMetres` | Cả hai ném `IllegalStateException` | D1 | Trả cự ly 0 khi Bảo chưa nối, làm hold bằng cước tối thiểu |

## Unit-test run

| Lệnh | Ngày | Kết quả |
|---|---|---|
| `scripts/unipass.sh test RideWalletScenarioTest,RideFareCalculatorTest,NotConnectedNetworkQueryTest` | 28/10/2026 | 27 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` (17 `RideWalletScenarioTest`, 8 `RideFareCalculatorTest`, 2 `NotConnectedNetworkQueryTest`) |
| `scripts/unipass.sh test` (cả bộ) | 28/10/2026 | 290 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` |
| `scripts/unipass.sh docs` | 28/10/2026 | `export=ok`, `check=ok`; `docs/api` không đổi (không có endpoint) |

## Fix log

Không có vòng sửa: lần chạy đầu của 27 test mới đạt hết.

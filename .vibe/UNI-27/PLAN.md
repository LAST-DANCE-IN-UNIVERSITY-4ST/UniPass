# Plan: UNI-27 — Wallet: giữ cước, hoàn phần thừa, trừ một lần

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026)
Spec: `.vibe/UNI-27/SPECS.md` (APPROVED 28/10/2026)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Một công thức, một backend: cước do `FareService` tính, Wallet không có công thức. Không migration, không thư viện mới, không endpoint HTTP.
Số cố định dùng trong test: buýt 6 km (cước thực 3.000 + 450×6 = 5.700), metro 700 m = 8.595 và 12.500 m = 18.625 (UNI-24 T1, T2). Cự ly đến cuối tuyến của bản giả (15.000 m và 6.000 m) do người dùng chốt ở Q2. Test không tính lại công thức: số kỳ vọng ghi sẵn thành hằng ở `TEST.md`.

## 1. Files

| # | File (dưới `server/src/main/java/vn/unipass/`) | Làm gì | Spec |
|---|---|---|---|
| F1 | `service/NetworkQuery.java` (mới) | Giao diện của Bảo, dùng bản giả: `distanceMetres(routeVariantId, fromSeqNo, toSeqNo)` (hiệu của `CumulativeDistanceM`) và `distanceToTerminalMetres(routeVariantId, fromSeqNo)` (đến điểm `IsTerminal`) | 1.2, Q1 |
| F2 | `service/impl/NotConnectedNetworkQuery.java` (mới) | Bản mặc định của production khi Bảo chưa nối bản thật: cả hai hàm ném `IllegalStateException` (không phải bean; `RideWalletServiceImpl` dùng khi `ObjectProvider<NetworkQuery>` trống, như `DenyAllEntitlementService` của UNI-25) | 1.2, Q1 |
| F3 | `service/RideWalletService.java` (mới) | Giao diện `Wallet` cho Bảo: `holdFare`, `releaseFare`, `chargeFare`. Chỉ hàm Java | 1.1 đến 1.5, 1.8, Q1 |
| F4 | `service/impl/RideWalletServiceImpl.java` (mới) | Thứ tự trong mục 2. Gọi `FareService`, `NetworkQuery`, `LedgerService.post`. Ghi `tblSystemLog` | 1.1 đến 1.8, Q3 đến Q9 |
| F5 | `dto/request/wallet/HoldFareCommand.java`, `ReleaseFareCommand.java`, `ChargeFareCommand.java` (mới) | Record đầu vào: `HoldFareCommand(transitAccountId, rideId, rideBusinessDate, routeVariantId, boardingSeqNo, onDate)`, `ReleaseFareCommand(rideId, rideBusinessDate, routeVariantId, boardingSeqNo, alightingSeqNo, fareRuleId)`, `ChargeFareCommand(transitAccountId, rideId, rideBusinessDate, routeVariantId, fromSeqNo, toSeqNo, onDate)`. Thiếu trường bắt buộc thì `IllegalArgumentException` (lỗi lập trình, không HTTP). `onDate` trống = hôm nay giờ Việt Nam | Q1, Q6, Q8 |
| F6 | `dto/response/wallet/FareHoldResult.java`, `FareReleaseResult.java`, `FareChargeResult.java` (mới) | Record kết quả: `FareHoldResult(ledgerEntryId, heldAmountVnd, fareRuleId, balanceVnd, replayed)`; `FareReleaseResult(releasedAmountVnd, ledgerEntryId hoặc trống, balanceVnd, replayed)`; `FareChargeResult(ledgerEntryId, chargedAmountVnd, fareRuleId, balanceVnd, replayed)`. `balanceVnd` là số dư lúc kết thúc lời gọi | Q1, Q5 |
| F7 | `service/calculator/RideFareCalculator.java` (mới) | Hàm thuần `long`: `releaseAmount(heldVnd, actualVnd)` (hold − thực; thực > hold thì `FARE_EXCEEDS_HOLD`), `requireCovers(balanceVnd, amountVnd)` (`INSUFFICIENT_BALANCE` khi `balance < amount`), `requireSameAmount(existingVnd, expectedVnd)` (`IDEMPOTENCY_CONFLICT` khi khác) | 1.3, Q3, Q5, Q6 |
| F8 | `repository/LedgerEntryJdbcRepository.java` (sửa) | Thêm `findActiveByRide(rideId, rideBusinessDate, type)`: dòng của chuyến theo loại mà chưa có dòng đảo trỏ tới. Vẫn chỉ `insert` và đọc | 1.7, Q5, Q6 |
| F9 | `repository/AccountBalanceJdbcRepository.java` (sửa) | `lock` trả `long` số dư hiện tại (trước trả `void`); chỗ gọi cũ bỏ qua giá trị | 1.1, Q3, Q5 |
| F10 | `exception/ErrorCode.java` (sửa) | Thêm `FARE_HOLD_NOT_FOUND` (404) và `FARE_EXCEEDS_HOLD` (422) | Q6 |
| F11 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-27-giu-hoan-tru-cuoc.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |

Đã làm ở bước 1 theo Q10 (stage ở bước 5): `docs/database/README.md` Q11, `docs/specs/architecture/03-giao-dien-module.md` Q11.

Không đụng: migration, `WalletService` và `WalletController` (hàm cho người dùng), `LedgerServiceImpl` (chỉ đọc `lock` mới trả giá trị), `FareService`, `docs/api` (không có endpoint; bước 4 vẫn chạy `scripts/unipass.sh docs` để chắc `check=ok` và không có diff).

## 2. Thiết kế

Mỗi hàm `@Transactional` ở `RideWalletServiceImpl`. Thứ tự giống nhau để khóa dòng số dư *trước* khi kiểm trùng và kiểm số dư (Q5): hai yêu cầu đồng thời xếp hàng rồi cái sau thấy dòng của cái trước.

**`holdFare(cmd)`** (UP-WAL-05, Q1 đến Q5, Q9):
1. Tài khoản không có → `WALLET_NOT_FOUND` (404); không `ACTIVE` → `WALLET_NOT_ACTIVE` (422).
2. `distance = networkQuery.distanceToTerminalMetres(variant, boardingSeq)`; `quote = fareService.calculateFare(BUS, ELECTRONIC, distance, onDate)`; `amount = quote.fareVnd`.
3. `ensureRow`, rồi `lock` lấy số dư.
4. `existing = findActiveByRide(rideId, date, FARE_HOLD)`. Có: khác tài khoản hoặc khác số tiền → `IDEMPOTENCY_CONFLICT` (409); giống → trả lại dòng đó với `replayed = true`, không ghi.
5. `requireCovers(balance, amount)` → `INSUFFICIENT_BALANCE` (422), không ghi gì (Q3 a, hạn mức âm không dùng).
6. `ledgerService.post(account, FARE_HOLD, DR, amount, LedgerSource.ofRide(rideId, date))`. Ghi `tblSystemLog` INFO. Trả `FareHoldResult` kèm `fareRuleId` của dòng giá đã dùng.

**`releaseFare(cmd)`** (UP-WAL-06, Q6, Q7, Q9):
1. `hold = findActiveByRide(rideId, date, FARE_HOLD)`; không có (kể cả đã bị đảo) → `FARE_HOLD_NOT_FOUND` (404). Tài khoản lấy từ dòng hold; không kiểm `ACTIVE`.
2. `actualVnd = fareService.quoteByFareRuleId(fareRuleId, networkQuery.distanceMetres(variant, boardingSeq, alightingSeq)).fareVnd`; `release = releaseAmount(hold.amount, actualVnd)` (thực > hold → `FARE_EXCEEDS_HOLD`).
3. `lock` số dư của tài khoản. `existing = findActiveByRide(…, FARE_RELEASE)`. Có: `requireSameAmount(existing.amount, release)`, rồi trả dòng đó `replayed = true`. Không có và `release == 0`: trả `releasedAmountVnd = 0`, không ghi dòng (07 B.5). Không có và `release > 0`: `post(account, FARE_RELEASE, CR, release, nguồn chuyến)`; INFO `tblSystemLog`.
Quên xuống: không có hàm nào, không gọi `releaseFare` thì không có dòng, hold nằm nguyên (Q7 a).

**`chargeFare(cmd)`** (UP-WAL-07, Q8): như `holdFare` nhưng `distance = networkQuery.distanceMetres(variant, fromSeq, toSeq)`, `quote = fareService.calculateFare(METRO, ELECTRONIC, distance, onDate)`, kiểm trùng theo `FARE_CHARGE`, ghi `DR FARE_CHARGE`.

Không hàm nào kiểm chủ ví hay quyền (Q9): bên gọi là hệ thống của Bảo.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Lý do |
|---|---|---|
| D1 | Khi Bảo chưa nối `NetworkQuery`, bản mặc định ném `IllegalStateException` (500) | Ứng dụng vẫn khởi động được (như `DenyAllEntitlementService` ở UNI-25) mà không âm thầm giữ sai cước |
| D2 | Không thêm migration hay chỉ mục. Tra dòng theo `RideId` quét bảng | Spec §3 "không migration nếu không đòi chỉ mục". Chỉ mục `(RideId, RideBusinessDate)` đề xuất khi sổ lớn (G1), tránh đụng số phiên bản migration với nhánh khác và bài kiểm `SchemaMigrationTest` |
| D3 | Kết quả có `balanceVnd` (số dư lúc kết thúc lời gọi) và `replayed` | Bảo cần số dư để quyết từ chối; `replayed` cho biết có phải gọi lại |
| D4 | Hold đã bị đảo (`REVERSAL`) coi như không có hold: `releaseFare` báo `FARE_HOLD_NOT_FOUND`, `holdFare` cho chuyến đó ghi một hold mới | Q6 (4) |
| D5 | Tìm dòng trùng theo (`RideId`, `RideBusinessDate`, loại); khác tài khoản cũng là `IDEMPOTENCY_CONFLICT` | Q5 nói "số tiền khác"; cùng chuyến mà khác ví là xung đột mạnh hơn |
| D6 | `holdFare` luôn tra giá `BUS`, kể cả BRT (FareService xếp BRT vào BUS) | CLAUDE.md "BRT is priced as BUS" |
| D7 | `RideWalletService` tách khỏi `WalletService` | Q1 |
| D8 | Chỉ ghi `tblSystemLog` khi có dòng sổ mới hoặc lời gọi bị từ chối vì thiếu tiền; lời gọi lại (replay) chỉ ghi log Spring | Tap-in và tap-out là đường nóng, không đẻ thêm dòng log cho thử lại |

## 4. Test

| Việc | Giá trị |
|---|---|
| Bản giả | `server/src/test/java/vn/unipass/wallet/FakeNetworkQuery.java` (mới) cài `NetworkQuery`, đăng ký `@Primary` trong `WalletScenarioSupport.TestBeans` (sửa). Dữ liệu: biến thể buýt A (`9001`): ga 1 = 0 m, ga 2 = 6.000 m, ga 3 = 15.000 m (cuối); biến thể buýt B (`9002`): ga 1 = 0 m, ga 2 = 6.000 m (cuối); biến thể metro (`9101`): ga 1 = 0 m, ga 2 = 700 m, ga 12 = 12.500 m (cuối) |
| Scenario | `server/src/test/java/vn/unipass/wallet/RideWalletScenarioTest.java` (mới): dùng lại `WalletScenarioSupport` (database `unipass_wallet_test`). Ca T1 đến T18 |
| Unit | `server/src/test/java/vn/unipass/service/calculator/RideFareCalculatorTest.java` (mới, không Spring), hàng U1 đến U7; `server/src/test/java/vn/unipass/service/impl/NotConnectedNetworkQueryTest.java` (mới), hàng U8 |
| Điều kiện chạy | `.env` và Postgres local. Người dùng (hoặc UniBot) chạy `scripts/unipass.sh test RideWalletScenarioTest,RideFareCalculatorTest,NotConnectedNetworkQueryTest`, rồi `scripts/unipass.sh test` (cả bộ) |

Bài kiểm tra hold/release của Bảo (tap-in, tap-out, ride) nằm ở task của Bảo; task này chỉ kiểm Wallet.

## 5. API docs (`unipass-api-docs`)

Không thêm hay đổi endpoint. `docs/api` không đổi; bước 4 chạy `scripts/unipass.sh docs` để xác nhận `check=ok`.

## 6. Overview (sau khi test đạt)

| File | Nội dung |
|---|---|
| chương 1 | Căn cứ: quy trình tạm giữ cước TRAMOC, hoàn phần thừa, quên xuống, trừ một lần cho metro |
| chương 2 | Thiết kế: giao diện `Wallet` và `NetworkQuery`, thứ tự khóa rồi kiểm trùng rồi kiểm số dư, mã lỗi, quyết định D1 đến D8 |
| chương 3 | Cài đặt và kiểm thử: bảng kết quả `TEST.md`, lệnh chạy |

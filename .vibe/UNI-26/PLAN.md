# Plan: UNI-26 — Sổ cái chỉ ghi thêm và sửa nạp ví

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026)
Spec: `.vibe/UNI-26/SPECS.md` (APPROVED 28/10/2026)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Một quy tắc, một backend. Không migration, không thư viện mới. Cột mới: không có.
Số tiền cố định (8.595; hold/release buýt; 216.585 + 83.415): task này **không** chạm giá, cước hay phân bổ, nên không có ca cố định nào. Ca hold và release chỉ mô phỏng bút toán `DR` và `CR` (Q5 a), không tính cước.

## 1. Files

| # | File (dưới `server/src/main/java/vn/unipass/`) | Làm gì | Spec |
|---|---|---|---|
| F1 | `enums/LedgerEntryType.java` (mới) | 9 giá trị đúng `CK_tblLedgerEntry_Type`; `isReversible()` = khác `REVERSAL` | 1.4a, Q4 (1) |
| F2 | `enums/LedgerDirection.java` (mới) | `CR`, `DR`; `sign()` (+1, −1); `opposite()` | 1.1, 1.4a |
| F3 | `enums/PaymentPurpose.java`, `PaymentMethod.java`, `PaymentDirection.java`, `PaymentStatus.java` (mới) | Đúng các CHECK của `V08` cho `tblPayment` | 1.3 |
| F4 | `entity/Payment.java` (mới) | Entity `tblPayment` (kế thừa `BaseEntity`, id gán từ mã, không `@GeneratedValue`): `paymentId`, `transitAccountId`, `purpose`, `method`, `direction`, `amountVnd`, `status`, `providerCode`, `providerTxnId`, `paidAt`, `ledgerEntryId`, `ledgerBusinessDate` | 1.3, Q1, Q8 |
| F5 | `repository/PaymentRepository.java` (mới) | `JpaRepository<Payment, UUID>` | 1.3 |
| F6 | `domain/ledger/LedgerSource.java` (mới) | Giá trị bất biến: đúng một nguồn trong `RideId` (kèm ngày), `TicketOrderId`, `PaymentId`, `RideAdjustmentId`; các hàm dựng `ofPayment`, `ofRide`, `ofTicketOrder`, `ofRideAdjustment`. Vi phạm "đúng một" thì ném `IllegalArgumentException` | 1.3, 1.8, V09 |
| F7 | `domain/ledger/LedgerEntryRecord.java` (mới) | Bản ghi chỉ đọc của một dòng sổ (id, ngày, giờ ghi, tài khoản, loại, hướng, số tiền, số dư sau, nguồn, dòng gốc nếu là dòng đảo) | 1.1, 1.4a |
| F8 | `domain/ledger/LedgerBusinessDate.java` (mới) | Hàm thuần `of(Instant)`: ngày theo `Asia/Ho_Chi_Minh` | Q9 |
| F9 | `domain/ledger/BalanceCheckResult.java` (mới) | `{transitAccountId, balanceVnd, ledgerSumVnd, matches, differenceVnd}`; `differenceVnd = balanceVnd − ledgerSumVnd`; dựng bằng hàm `of(...)` dùng phép trừ có kiểm tràn | 1.6, Q6 |
| F10 | `repository/LedgerEntryJdbcRepository.java` (mới) | JDBC (`JdbcTemplate`). **Chỉ có** `insert` (trả `LedgerEntryId`), `findById`, `existsReversalOf`, `sumSignedByAccount`. Không có câu lệnh sửa hay xóa nào | 1.5, 1.2 |
| F11 | `repository/AccountBalanceJdbcRepository.java` (mới) | JDBC: `ensureRow` (`insert ... on conflict do nothing`), `lockRow` (`select ... for update`), `credit` và `debit` (một `UPDATE ... RETURNING` cộng `delta`, kèm điều kiện chống tràn số hoặc xuống dưới `-OverdraftLimitVnd`), `setLastLedgerEntry` | 1.2, 1.4, Q4 (4), Q5 |
| F12 | `service/LedgerService.java`, `service/impl/LedgerServiceImpl.java` (mới) | `post(transitAccountId, type, direction, amountVnd, source)`: **nơi duy nhất ghi sổ** (1.8). `reverseEntry(ledgerEntryId, reason)` (Q3 a, không HTTP). `checkBalance(transitAccountId)` (Q6 a) | 1.2, 1.4a, 1.6, 1.8, Q3 đến Q6 |
| F13 | `service/AccountOwnership.java`, `service/impl/PassengerAccountOwnership.java` (mới) | `isOwner(userAccountId, transitAccountId)`: tra `PassengerRepository.findByUserAccountId` rồi so với `TransitAccount.passengerId` (Q2 a) | 1.7, Q2 |
| F14 | `service/impl/WalletServiceImpl.java` (sửa), `service/WalletService.java` (giữ) | `topUp` và `getBalance` theo mục 2 | 1.1 đến 1.4, 1.7, 1.9, Q7, Q8 |
| F15 | `dto/response/wallet/WalletBalanceResponse.java` (sửa) | Thêm `ledgerEntryId` (`Long`, có ở `topUp`, trống ở `getBalance`) | Q10 |
| F16 | `dto/request/wallet/TopUpRequest.java` (sửa) | `idempotencyKey` thêm `@Size(max = 80)` (độ dài cột `ProviderTxnId`); mô tả mới: được ghi lại, chưa chặn trùng | Q8 (a) |
| F17 | `exception/ErrorCode.java` (sửa) | Thêm `WALLET_NOT_ACTIVE` (422, Q7), `LEDGER_ENTRY_NOT_FOUND` (404), `LEDGER_ENTRY_ALREADY_REVERSED` (409), `LEDGER_ENTRY_NOT_REVERSIBLE` (422) | Q4, Q7 |
| F18 | `controller/WalletController.java` (sửa) | Chú thích OpenAPI (mục 5) và `@PreAuthorize("hasAuthority('WALLET:TOPUP')")` trên `topUp` (D6). Không đổi đường dẫn | Q10, 1.7 |
| F19 | `database/WalletDemoSeeder.java` (mới) | `CommandLineRunner` chỉ chạy khi `unipass.seed.wallet-demo.enabled=true`; mục 3 | 1.10, Q7 |
| F20 | `server/src/main/resources/application.properties` (sửa, thêm một dòng) | `unipass.seed.wallet-demo.enabled=${SEED_WALLET_DEMO:false}` | 1.10 |
| F21 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-26-so-cai-nap-vi.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |
| F22 | `docs/api/thu.md`, `docs/api/openapi.json` (sinh lại) | Bước 4: `scripts/unipass.sh docs` | `unipass-api-docs` |

| F23 | `docs/agent/orchestrator.md`, `CLAUDE.md`, `AGENTS.md`, `.cursor/rules/unipass-orchestrator.mdc` (sửa) | Quy tắc đổi thiết kế (Q11): không tự bỏ, đổi tên hay chuyển bảng/cột; hỏi lý do, đưa phương án A đến D, ghi lại ở bốn nơi | Q11 |
| F24 | `.cursor/skills/` và `.claude/skills/` (giống hệt nhau): `unipass-analyze-specs`, `unipass-plan`, `unipass-review` (cả `references/checklist.md`), `unipass-deliver` (sửa) | Đưa quy tắc vào bước 1, 2, review và giao hàng | Q11 |

Không đụng: migration (V01 đến V18), `AccountBalance` và `TransitAccount` (entity), `.env*`, `SecurityConfig`, mọi file của Bảo và Kiên ngoài những dòng seed ở F19.

## 2. Thiết kế

**`LedgerServiceImpl.post(account, type, direction, amountVnd, source)`** (`@Transactional`, mặc định `REQUIRED`):
1. Từ chối ngay (`IllegalArgumentException`, lỗi lập trình, không HTTP): `type == REVERSAL` (chỉ `reverseEntry` ghi dòng đảo), `amountVnd <= 0`.
2. Tài khoản không có trong `tblTransitAccount` → `WALLET_NOT_FOUND` (404).
3. `ensureRow` (số dư 0, hạn mức 0 nếu chưa có), rồi `credit` hoặc `debit`:
   - `credit`: `update tblAccountBalance set BalanceVnd = BalanceVnd + :a, RowVersion = RowVersion + 1, UpdatedAt = :now where TransitAccountId = :id and BalanceVnd <= :ceiling returning BalanceVnd`, với `ceiling = Long.MAX_VALUE − a` (tính ở Java, không tràn). Không có dòng nào được cập nhật → `INVALID_MONEY_AMOUNT` (400, tràn số).
   - `debit`: cùng dạng, điều kiện `BalanceVnd >= -OverdraftLimitVnd + :a`. Không có dòng nào → `INSUFFICIENT_BALANCE` (422).
4. `insert` dòng sổ: `PostedAt = OffsetDateTime.now(clock)`, `BusinessDate = LedgerBusinessDate.of(PostedAt)`, `BalanceAfterVnd` = số dư mới, nguồn từ `LedgerSource`.
5. `setLastLedgerEntry`. Trả `LedgerEntryRecord`.
Mọi bước chung một transaction: lỗi ở bước nào cũng hủy cả bút toán, kể cả số dư (1.1).

**`reverseEntry(ledgerEntryId, reason)`** (Q3 a, Q4):
1. `reason` rỗng → `IllegalArgumentException`. Dòng gốc không có → `LEDGER_ENTRY_NOT_FOUND`. Loại `REVERSAL` → `LEDGER_ENTRY_NOT_REVERSIBLE`.
2. `lockRow` của tài khoản (khóa số dư, nên hai lần đảo cùng lúc phải xếp hàng), rồi `existsReversalOf` → `LEDGER_ENTRY_ALREADY_REVERSED` (409).
3. Ghi dòng `REVERSAL` ngược `Direction`, cùng `AmountVnd`, cùng nguồn với dòng gốc, `ReversalOfLedgerEntryId` và `ReversalOfBusinessDate` của dòng gốc, bằng chung đường của `post`. Số dư xuống dưới `-OverdraftLimitVnd` → `INSUFFICIENT_BALANCE` (Q4 (4)).
4. Ghi `tblSystemLog` (`INFO`): id dòng gốc, id dòng đảo, lý do (Q4 (5)).

**`checkBalance(account)`** (Q6 a): `balanceVnd` (0 nếu chưa có dòng số dư) và `ledgerSumVnd = Σ(CR) − Σ(DR)` (0 nếu chưa có dòng sổ). Không khớp thì ghi một dòng `ERROR` vào `tblSystemLog` và `log.error`; trả `BalanceCheckResult`.

**`WalletServiceImpl.topUp(transitAccountId, request)`** (`@Transactional`):
1. `userId = currentUserService.currentUserId()` (không đăng nhập → 401). Số tiền: `MoneyUtils.requireValidVnd`.
2. Tài khoản đi lại không có → `WALLET_NOT_FOUND` (404). Không phải chủ (`AccountOwnership.isOwner`) → `UNAUTHORIZED` (403). Không `ACTIVE` → `WALLET_NOT_ACTIVE` (422).
3. Thêm `Payment` (`saveAndFlush`, `PaymentId = UUID.randomUUID()`, `WALLET_TOPUP`, `PAYMENT_GATEWAY`, `IN`, `SUCCEEDED`, `ProviderTxnId = idempotencyKey`, `ProviderCode` trống, `PaidAt` bằng giờ ghi, `CreatedBy` và `UpdatedBy` bằng `userId`).
4. `ledgerService.post(account, TOPUP, CR, amount, LedgerSource.ofPayment(paymentId))`.
5. Gắn `LedgerEntryId` và `LedgerBusinessDate` lên `Payment`. Trả `WalletBalanceResponse` có `ledgerEntryId`.
`getBalance`: cùng bước 1 và 2 (không có bước kiểm `ACTIVE`: xem số dư của ví khóa vẫn được).

## 3. Seeder dữ liệu thử (F19, spec 1.10)

Chạy khi `unipass.seed.wallet-demo.enabled=true` (người vận hành đặt `SEED_WALLET_DEMO=true` trong `.env` của họ; agent không sửa `.env`). Dùng lại `unipass.seed.staff-email-domain` và `unipass.seed.staff-password` cho đăng nhập: `pax01@<miền>`, `pax02@<miền>`, `pax03@<miền>`. Chạy lại không tạo trùng (đã có `UserAccountId` của PAX-01 thì bỏ qua cả nhóm).

UUID cố định, dạng `00000000-0000-7000-<nhóm 4 bảng>-<12 số thứ tự>`:

| Bảng | Nhóm | Mã ngắn → UUID đầy đủ có trong bảng tra ở đầu file seeder |
|---|---|---|
| `tblUserAccount` | `8001` | `PAX-01` … `PAX-03` → `…-8001-000000000001` … `…03` |
| `tblPassenger` | `8002` | `…-8002-00000000000N` |
| `tblTransitAccount` | `8003` | `…-8003-00000000000N` |
| `tblPayment` | `8004` | `…-8004-000000000002` (chỉ PAX-02) |

| Mã | Hành khách | Ví | Số dư |
|---|---|---|---|
| `PAX-01` | Hành khách thử 1 (ví 0 đồng) | `ACTIVE` | 0 |
| `PAX-02` | Hành khách thử 2 (ví có tiền) | `ACTIVE` | 100.000, từ một lần nạp qua `LedgerService.post` có `tblPayment` |
| `PAX-03` | Hành khách thử 3 (ví bị khóa) | `SUSPENDED` | 0 |

Ví `STORED_VALUE`, hạn mức 0. Tài khoản `PASSENGER`, `ACTIVE`, được cấp vai trò `PASSENGER`, `EMAIL_OTP` đã xác minh như đăng ký thật. Người tạo là tài khoản `SYSTEM`. Dòng `tblUserAccount`, `tblPassenger`, `tblTransitAccount` ghi bằng JDBC vì khóa cố định (entity dùng `@GeneratedValue`); `tblPayment` và sổ đi qua `PaymentRepository` và `LedgerService`.

## 4. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Lý do |
|---|---|---|
| D1 | Thứ tự lỗi: không đăng nhập 401 → ví không tồn tại 404 → không phải chủ 403 → ví không `ACTIVE` 422 | Spec không nói thứ tự. Không thể kiểm chủ của một ví không có. Cái giá: người lạ biết được một id ví có tồn tại hay không |
| D2 | Số dư cộng bị tràn `long` → `INVALID_MONEY_AMOUNT` (400) | Q1.4 nói "kiểm tràn số", không nói mã lỗi; chọn mã tiền không hợp lệ có sẵn |
| D3 | Mã lỗi mới cho dòng đảo: `LEDGER_ENTRY_NOT_FOUND` 404, `LEDGER_ENTRY_ALREADY_REVERSED` 409, `LEDGER_ENTRY_NOT_REVERSIBLE` 422 | Q4 nói "báo lỗi" mà không đặt tên |
| D4 | `differenceVnd = balanceVnd − ledgerSumVnd` (dương: số dư lớn hơn sổ) | Q6 chỉ nêu tên trường |
| D5 | Sổ và số dư ghi bằng JDBC, không có entity `LedgerEntry` | Khóa chính ghép (`LedgerEntryId`, `BusinessDate`) cộng cột identity không dùng được với `@GeneratedValue` của JPA; cần `UPDATE ... RETURNING` nguyên tử (05 §4.2). Bảng Data của spec ghi "entity và repository mới": chỉ khác ở chữ "entity" |
| D6 | **Đổi 28/10/2026 (người dùng chọn):** `POST top-up` kiểm hai lớp: `@PreAuthorize("hasAuthority('WALLET:TOPUP')")` rồi kiểm chủ tài khoản. `GET balance` chỉ kiểm chủ vì V17 chưa có quyền đọc ví. Ca T33 | Quyền ở V17 không còn là quyền không ai kiểm; gỡ vai trò thì ngừng nạp được ngay (quyền nạp lại mỗi request) |
| D7 | `ensureRow` chạy ở `post` cho mọi loại bút toán (không chỉ `TOPUP`) | Một nơi duy nhất ghi sổ (1.8). Bút toán `DR` lên ví chưa có dòng số dư tự thất bại `INSUFFICIENT_BALANCE` |
| D8 | `idempotencyKey` dài hơn 80 ký tự → 400 | Cột `ProviderTxnId` dài 80 (V08) |
| D9 | Đăng nhập của hành khách thử dùng chung mật khẩu và miền email của bộ seed nhân viên | Không viết mật khẩu vào mã; cùng cách `StaffSeeder` |

## 5. API docs (`unipass-api-docs`)

| Endpoint | Tag | Công khai | Lỗi nghiệp vụ trong `@ApiResponses` |
|---|---|---|---|
| `GET /api/v1/wallets/{transitAccountId}/balance` | `Wallet` | Không (đăng nhập) | 200, 403 `UNAUTHORIZED` (không phải chủ), 404 `WALLET_NOT_FOUND` |
| `POST /api/v1/wallets/{transitAccountId}/top-up` | `Wallet` | Không | 200, 400 `INVALID_MONEY_AMOUNT`, 403 `UNAUTHORIZED`, 404 `WALLET_NOT_FOUND`, 422 `WALLET_NOT_ACTIVE` |

Nhóm `Thu` trong `OpenApiConfig` đã có `/wallets/**`. DTO cần `@Schema`: `WalletBalanceResponse.ledgerEntryId`, `TopUpRequest.idempotencyKey`. Tiếng Anh. Liệt kê cả phản hồi 200 (bài học UNI-24). File sinh: `docs/api/thu.md`, `docs/api/openapi.json`.

## 6. Test

| Việc | Giá trị |
|---|---|
| Support | `server/src/test/java/vn/unipass/wallet/WalletScenarioSupport.java` (mới): toàn ứng dụng trên database `unipass_wallet_test`, Flyway V01 đến V18, bật seeder ví thử, đồng hồ `SettableClock`, `admin()` (kết nối chủ sở hữu) và các hàm dựng hành khách, ví, đăng nhập. Mỗi test dùng id ngẫu nhiên, không xóa dữ liệu giữa các test (sổ chỉ ghi thêm) |
| Scenario nạp ví (HTTP) | `server/src/test/java/vn/unipass/wallet/WalletTopUpScenarioTest.java` (mới): T1 đến T6, T9 đến T18, T33 |
| Scenario sổ (gọi `LedgerService`) | `server/src/test/java/vn/unipass/wallet/LedgerScenarioTest.java` (mới): T19 đến T29 (T32 là review tĩnh, không có test động) |
| Scenario DB và seed | `server/src/test/java/vn/unipass/wallet/LedgerAppendOnlyScenarioTest.java` (T7, T8) và `WalletDemoSeedScenarioTest.java` (T30, T31): mới |
| Unit | `server/src/test/java/vn/unipass/domain/ledger/LedgerDomainTest.java` (mới, không Spring): U1 đến U6 |
| Điều kiện chạy | `.env` và Postgres local (`POSTGRES_APP_PASSWORD` cho ca đăng nhập bằng vai trò ứng dụng). Người dùng gõ `unipass test WalletTopUpScenarioTest,LedgerScenarioTest,LedgerAppendOnlyScenarioTest,WalletDemoSeedScenarioTest,LedgerDomainTest`, rồi `unipass test` (cả bộ) |

Số tiền trong test là số đầu vào do test đặt (ví dụ nạp 100.000), số cần so là tổng cộng trừ đơn giản của các số đó, ghi sẵn thành hằng ở cột Expected của `TEST.md`. Không có ca nào dùng công thức cước.

## 7. Overview (sau khi test đạt)

| File | Nội dung |
|---|---|
| chương 1 | Căn cứ: sổ cái chỉ ghi thêm, dòng đảo, số dư bằng tổng sổ; vì sao nạp ví cần `tblPayment` |
| chương 2 | Thiết kế: một nơi ghi sổ, thứ tự trong transaction, chống tràn số và âm quá hạn mức, kiểm quyền sở hữu, bảng seed |
| chương 3 | Cài đặt và kiểm thử: bảng kết quả `TEST.md`, lệnh chạy, API (`docs/api/thu.md`) |

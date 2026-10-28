# Delivery: UNI-26

## What landed

Sổ cái chỉ ghi thêm và sửa nạp ví (module Thu, Tuấn Anh). Spec: `.vibe/UNI-26/SPECS.md` (Q1 đến Q11 có Answer). Kết quả: 263/263 test đạt, 61 test của UNI-26.

- **Một nơi ghi sổ.** `LedgerService.post` ghi dòng `tblLedgerEntry` và cộng/trừ `tblAccountBalance` trong một transaction. Một câu `UPDATE ... RETURNING` nguyên tử, điều kiện chặn tràn số `long` và số dư xuống dưới `-OverdraftLimitVnd`.
- **Nạp ví.** `POST /api/v1/wallets/{id}/top-up` thêm một `tblPayment` (`WALLET_TOPUP`, đã thành công), một dòng sổ `TOPUP` `CR` và số dư mới, rồi gắn `LedgerEntryId` lên dòng thanh toán. Phản hồi có `ledgerEntryId`.
- **Quyền.** Nạp cần quyền `WALLET:TOPUP` và phải là chủ tài khoản (D6); xem số dư chỉ kiểm chủ. Lỗi mới: 403, 404 `WALLET_NOT_FOUND`, 422 `WALLET_NOT_ACTIVE`.
- **Dòng đảo.** `LedgerService.reverseEntry`: dòng `REVERSAL` ngược hướng, cùng số tiền và nguồn; mỗi dòng đảo một lần, không đảo dòng đảo, từ chối khi làm số dư xuống dưới hạn mức; lý do ghi `tblSystemLog`. Hàm Java, chưa có endpoint.
- **Kiểm tra số dư bằng tổng sổ.** `LedgerService.checkBalance`; lệch thì ghi `ERROR` vào `tblSystemLog`.
- **Sổ chỉ ghi thêm.** Mã không có câu sửa hay xóa sổ; DB chặn bằng trigger (V09) và thu hồi quyền (V13). Test xác nhận cả hai.
- **Dữ liệu thử.** `WalletDemoSeeder` (`pax01` ví 0, `pax02` ví 100.000 có dòng thanh toán và sổ khớp, `pax03` ví bị khóa), chỉ chạy khi `SEED_WALLET_DEMO=true`.
- **Quy tắc đổi thiết kế (Q11).** Không tự bỏ, đổi tên hay chuyển bảng/cột; phải hỏi lý do, đưa phương án và ghi vào bốn nơi. Có trong `docs/agent/orchestrator.md`, `CLAUDE.md`, `AGENTS.md`, rule orchestrator và bốn skill.

Quyết định thiết kế chờ nhóm biết (PLAN §4): D1 thứ tự lỗi 404 trước 403; D2 tràn số báo `INVALID_MONEY_AMOUNT`; D3 ba mã lỗi dòng đảo; D4 chênh lệch bằng số dư trừ tổng sổ; D5 sổ ghi bằng JDBC, entity chỉ đọc để task sao kê; D6 kiểm quyền hai lớp; D7 tạo dòng số dư ở bút toán đầu tiên; D8 khóa idempotency tối đa 80 ký tự; D9 hành khách thử dùng mật khẩu và miền email của seed nhân viên.

Chưa làm (đề xuất, SPECS §6): G1 chặn nạp lặp theo `idempotencyKey` (UP-SALE-05); G2 `GET balance` của ví chưa nạp lần nào trả 404; G3 xử lý khi đảo dòng nạp mà khách đã tiêu hết; G4 job đêm gọi `checkBalance`; G5 trả 404 cho cả hai trường hợp ở D1. **Nạp ví hiện là mô phỏng** (chưa có cổng thanh toán, Q1 a): chủ ví tự nạp số tiền bất kỳ. Phải thay bằng kết quả từ cổng thật hoặc tắt trước khi chạy thật.

## Files to add

Danh sách đầy đủ ở mục "Files staged" dưới đây.

## Files staged

Mã server (`server/src/main/java/vn/unipass/`):
- `controller/WalletController.java`, `dto/request/wallet/TopUpRequest.java`, `dto/response/wallet/WalletBalanceResponse.java`, `exception/ErrorCode.java`, `service/impl/WalletServiceImpl.java` (sửa)
- `database/WalletDemoSeeder.java`, `entity/Payment.java`, `enums/{LedgerDirection,LedgerEntryType,PaymentDirection,PaymentMethod,PaymentPurpose,PaymentStatus}.java` (mới)
- `domain/ledger/{BalanceCheckResult,LedgerBusinessDate,LedgerEntryRecord,LedgerSource}.java` (mới)
- `repository/{AccountBalanceJdbcRepository,LedgerEntryJdbcRepository,PaymentRepository}.java` (mới)
- `service/{AccountOwnership,LedgerService}.java`, `service/impl/{LedgerServiceImpl,PassengerAccountOwnership}.java` (mới)
- `server/src/main/resources/application.properties` (thêm một dòng `unipass.seed.wallet-demo.enabled`)

Test (`server/src/test/java/vn/unipass/`): `wallet/` (5 file), `domain/ledger/LedgerDomainTest.java`.

Tài liệu: `docs/api/thu.md`, `docs/api/openapi.json`; `docs/overview/00-muc-luc.md` và ba trang `uni-26-so-cai-nap-vi.md` (chương 1, 2, 3).

Quy trình: `docs/agent/orchestrator.md`, `CLAUDE.md`, `AGENTS.md`, `.cursor/rules/unipass-orchestrator.mdc`, `.cursor/skills/` và `.claude/skills/` (`unipass-analyze-specs`, `unipass-plan`, `unipass-review` kèm `references/checklist.md`, `unipass-deliver`).

Nhật ký task: cả thư mục `.vibe/UNI-26/`.

Không stage: `.env.example` (đã sửa trước task này, không phải của UNI-26), `.mcp.json`, `.cursor/agent-gate.json`.

## Commit message

`UNI-26: append-only ledger, wallet top-up through one write path, reversal and balance check`

## Human does this

1. Xem lại các file đã stage (`git diff --cached --stat`).
2. Commit với message ở trên.
3. Triển khai theo mục Run và Config. Nếu muốn dữ liệu thử: đặt `SEED_WALLET_DEMO=true` trong `.env` của bạn, khởi động lại server, đăng nhập `pax01@<SEED_STAFF_EMAIL_DOMAIN>` với `SEED_STAFF_PASSWORD`.
4. Báo team: xem mục "Thay đổi thiết kế cần báo team" và D1 đến D9 ở trên.

## Run

- Test: `scripts/unipass.sh test` (cả bộ) hoặc `scripts/unipass.sh test WalletTopUpScenarioTest,LedgerScenarioTest,LedgerAppendOnlyScenarioTest,WalletDemoSeedScenarioTest,LedgerDomainTest`.
- API docs: `scripts/unipass.sh docs` (kết thúc bằng `check=ok`).
- Server: `scripts/unipass.sh`.
- Không có migration mới.

## Config

Tên biến môi trường, không có giá trị:
- `SEED_WALLET_DEMO` (mới, tùy chọn, mặc định `false`): bật dữ liệu thử ví.
- Đã có và dùng lại: `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD` (đăng nhập `pax01` đến `pax03`), `POSTGRES_APP_PASSWORD` (test T8a đăng nhập bằng vai trò ứng dụng).

## Tests that passed

`scripts/unipass.sh test` ngày 28/10/2026: **263 test, 0 lỗi, 0 bỏ qua, BUILD SUCCESS**. 61 test của UNI-26: `LedgerDomainTest` 22, `WalletTopUpScenarioTest` 23, `LedgerScenarioTest` 11, `LedgerAppendOnlyScenarioTest` 3, `WalletDemoSeedScenarioTest` 2. Lần chạy đầu có 1 lỗi test (T8a, vị trí kiểm chữ "permission denied"), đã sửa test, không đổi giá trị mong đợi. `scripts/unipass.sh docs`: `export=ok`, `check=ok`. Chi tiết: `.vibe/UNI-26/TEST.md`.

## Thay đổi thiết kế cần báo team

Không có bảng hay cột nào bị bỏ, đổi tên hoặc chuyển. Task chỉ thêm entity `Payment` cho `tblPayment` (bảng của Tuấn Anh) và seeder dev ghi dòng thử vào `tblUserAccount` (Kiên) và `tblPassenger` (Bảo), người dùng đã đồng ý ở Q7.

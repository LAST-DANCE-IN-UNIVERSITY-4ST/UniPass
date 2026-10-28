Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: `.vibe/UNI-26/SPECS.md`, `.vibe/UNI-26/PLAN.md`, `docs/database/05-account-wallet.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế sổ cái và nạp ví

## 2.1. Yêu cầu chức năng

- Nạp ví: một dòng `tblPayment`, một dòng sổ `TOPUP` `CR` và số dư mới trong một giao dịch (UP-WAL-01).
- Sổ chỉ ghi thêm; sai thì ghi dòng đảo (UP-WAL-08).
- Hàm kiểm tra số dư bằng tổng sổ.
- Chỉ chủ tài khoản được nạp và xem số dư.
- Dữ liệu thử cho module Thu.

## 2.2. Một nơi duy nhất ghi sổ

Mọi dòng sổ (nạp, dòng đảo, và sau này giữ, hoàn, trừ cước) đi qua `LedgerService.post`. Thứ tự trong một giao dịch:

| Bước | Việc |
|---|---|
| 1 | Tạo dòng số dư (0 đồng, hạn mức 0) nếu tài khoản chưa có |
| 2 | Một câu `UPDATE ... RETURNING` cộng hoặc trừ số tiền và lấy số dư mới. Điều kiện của câu lệnh chặn số dư vượt giới hạn số nguyên và chặn số dư xuống dưới `-OverdraftLimitVnd` |
| 3 | Thêm dòng sổ với `BalanceAfterVnd` là số dư mới, `PostedAt` theo đồng hồ, `BusinessDate` theo ngày Việt Nam |
| 4 | Gắn `LastLedgerEntryId` vào dòng số dư |

Hai lần nạp đồng thời xếp hàng ở bước 2 nên không mất tiền. Lỗi ở bước nào cũng hủy cả giao dịch, kể cả số dư.

## 2.3. Nạp ví

`WalletService.topUp` kiểm: đã đăng nhập; tài khoản tồn tại (404); người gọi là chủ (403); ví đang `ACTIVE` (422). Sau đó thêm `tblPayment` (đã thành công), gọi `post`, rồi gắn `LedgerEntryId` và `LedgerBusinessDate` lên dòng thanh toán. Khóa `idempotencyKey` (tối đa 80 ký tự) được ghi vào `ProviderTxnId` nhưng chưa chặn nạp lặp; việc đó để cho task idempotency riêng.

## 2.4. Dòng đảo và kiểm tra số dư

| Quy tắc | Nội dung |
|---|---|
| Loại được đảo | Mọi loại trừ `REVERSAL` |
| Số lần | Một dòng đảo một lần; hai yêu cầu đồng thời xếp hàng nhờ khóa dòng số dư |
| Nguồn | Dòng đảo mang cùng nguồn với dòng gốc |
| Số dư | Đảo làm số dư xuống dưới hạn mức thì báo `INSUFFICIENT_BALANCE` |
| Lý do | Ghi vào `tblSystemLog` |
| Kiểm tra | `checkBalance` trả số dư, tổng sổ, khớp hay lệch và chênh lệch (số dư trừ tổng sổ); lệch thì ghi một dòng `ERROR` |

Dòng đảo và hàm kiểm tra là hàm trong tầng `service`, chưa có endpoint HTTP.

## 2.5. Kiểm quyền

Nạp ví kiểm hai lớp: người gọi phải có quyền `WALLET:TOPUP` (vai trò `PASSENGER` hoặc `OPERATOR_STAFF`, kiểm bằng `@PreAuthorize`), rồi phải là chủ tài khoản. Gỡ vai trò thì ngừng nạp được ngay vì quyền được nạp lại ở mỗi yêu cầu. Xem số dư chỉ kiểm chủ vì V17 chưa có quyền đọc ví.

Kiểm chủ dùng giao diện `AccountOwnership.isOwner` của module Thu; bản chạy thật tra hồ sơ hành khách theo tài khoản đăng nhập rồi so với chủ của tài khoản đi lại. Nhân viên có quyền nạp nhưng không phải chủ thì nhận 403.

## 2.6. Dữ liệu thử

`WalletDemoSeeder` chạy khi đặt `SEED_WALLET_DEMO=true`, không nằm trong migration. Ba hành khách `pax01` đến `pax03`: ví 0 đồng, ví 100.000 đồng (có dòng thanh toán và dòng sổ khớp), ví bị khóa. Khóa chính là UUID cố định, mỗi bảng một nhóm số riêng ở đoạn thứ tư (`8001` tài khoản, `8002` hành khách, `8003` tài khoản đi lại, `8004` thanh toán). Khóa là UUID vì thiết kế ID của dự án ([README.md](../../../database/README.md) mục 4, lớp E) chọn UUID cho thực thể nghiệp vụ để khó đoán và sinh ở ứng dụng.

## 2.7. Điểm cần xác nhận

- Thứ tự lỗi 404 trước 403 cho người lạ thử id ví (lộ việc ví có tồn tại).
- Tràn số báo `INVALID_MONEY_AMOUNT`; ba mã lỗi mới của dòng đảo: `LEDGER_ENTRY_NOT_FOUND`, `LEDGER_ENTRY_ALREADY_REVERSED`, `LEDGER_ENTRY_NOT_REVERSIBLE`.
- `GET balance` của ví `ACTIVE` chưa nạp lần nào trả 404 vì chưa có dòng số dư.
